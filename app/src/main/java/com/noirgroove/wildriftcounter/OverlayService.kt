package com.noirgroove.wildriftcounter

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.*
import android.widget.*

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var btnView: View? = null
    private var panelView: View? = null

    // 패널 상태를 멤버 변수로 관리
    private var filteredList: List<ChampionInfo> = emptyList()
    private var filterPos = "전체"
    private var searchText = ""

    // 패널 내부 뷰 참조 (멤버 변수)
    private var lvRef: ListView? = null
    private var resLayoutRef: LinearLayout? = null
    private var tvHdrRef: TextView? = null
    private var tvCntRef: TextView? = null
    private var tvRsnRef: TextView? = null
    private val posBtnList = mutableListOf<TextView>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        Handler(Looper.getMainLooper()).postDelayed({ addBtn() }, 300)
    }

    private var btnParams: WindowManager.LayoutParams? = null
    private var dragStartX = 0f; private var dragStartY = 0f
    private var dragInitX = 0; private var dragInitY = 0
    private var hasDragged = false

    private fun addBtn() {
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 20; y = 300 }

        val tv = object : TextView(this) {
            override fun onTouchEvent(e: MotionEvent): Boolean {
                val bp = btnParams ?: return true
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        dragStartX = e.rawX; dragStartY = e.rawY
                        dragInitX = bp.x; dragInitY = bp.y
                        hasDragged = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (e.rawX - dragStartX).toInt()
                        val dy = (e.rawY - dragStartY).toInt()
                        if (Math.abs(dx) > 5 || Math.abs(dy) > 5) {
                            hasDragged = true
                            bp.x = dragInitX + dx
                            bp.y = dragInitY + dy
                            runCatching { wm.updateViewLayout(this, bp) }
                        }
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!hasDragged) togglePanel()
                    }
                }
                return true
            }
        }.apply {
            text = "⚔"
            textSize = 28f
            setTextColor(Color.parseColor("#C89B3C"))
            setBackgroundColor(Color.parseColor("#DD0D0D1A"))
            setPadding(20, 14, 20, 14)
        }

        btnParams = p
        try { wm.addView(tv, p); btnView = tv }
        catch (e: Exception) { Toast.makeText(this, "버튼오류: ${e.message}", Toast.LENGTH_LONG).show() }
    }

    private fun togglePanel() {
        if (panelView != null) {
            runCatching { wm.removeView(panelView) }
            panelView = null
            lvRef = null; resLayoutRef = null
            tvHdrRef = null; tvCntRef = null; tvRsnRef = null
            posBtnList.clear()
        } else {
            try { showPanel() }
            catch (e: Exception) {
                Toast.makeText(this, "패널오류: ${e.javaClass.simpleName}: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showPanel() {
        val sw = resources.displayMetrics.widthPixels
        val sh = resources.displayMetrics.heightPixels

        val p = WindowManager.LayoutParams(
            (sw * 0.88f).toInt(), (sh * 0.80f).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F20D0D1A"))
            setPadding(14, 14, 14, 10)
        }

        // 헤더
        val hdr = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        hdr.addView(TextView(this).apply {
            text = "⚔ 카운터 가이드"; textSize = 15f
            setTextColor(Color.parseColor("#C89B3C"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        hdr.addView(object : TextView(this) {
            override fun onTouchEvent(e: MotionEvent): Boolean {
                if (e.action == MotionEvent.ACTION_UP) togglePanel()
                return true
            }
        }.apply { text = " ✕ "; textSize = 22f; setTextColor(Color.WHITE) })
        root.addView(hdr)

        root.addView(View(this).apply {
            setBackgroundColor(Color.parseColor("#C89B3C"))
            layoutParams = LinearLayout.LayoutParams(-1, 1).apply { setMargins(0,8,0,8) }
        })

        // 검색
        val et = EditText(this).apply {
            hint = "챔피언 검색..."; setHintTextColor(Color.parseColor("#777777"))
            setTextColor(Color.WHITE); textSize = 13f; isSingleLine = true
            setPadding(12,8,12,8); setBackgroundColor(Color.parseColor("#1E1E3A"))
            layoutParams = LinearLayout.LayoutParams(-1,-2).apply { setMargins(0,0,0,8) }
        }
        root.addView(et)

        // 포지션 버튼 행
        val posRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1,-2).apply { setMargins(0,0,0,8) }
        }
        posBtnList.clear()
        listOf("전체","탑","정글","미드","원딜","서폿").forEach { pos ->
            val isSelected = (pos == filterPos)
            val btn = object : TextView(this) {
                override fun onTouchEvent(e: MotionEvent): Boolean {
                    if (e.action == MotionEvent.ACTION_UP) {
                        filterPos = pos
                        refreshPosBtns()
                        updateList()
                    }
                    return true
                }
            }.apply {
                text = pos; textSize = 11f; gravity = Gravity.CENTER
                setPadding(8,6,8,6)
                setBackgroundColor(if (isSelected) Color.parseColor("#C89B3C") else Color.parseColor("#191930"))
                setTextColor(if (isSelected) Color.parseColor("#0D0D1A") else Color.parseColor("#AAAAAA"))
                layoutParams = LinearLayout.LayoutParams(0,-2,1f).apply { setMargins(2,0,2,0) }
            }
            posBtnList.add(btn)
            posRow.addView(btn)
        }
        root.addView(posRow)

        // 리스트
        val lv = ListView(this).apply {
            divider = null; dividerHeight = 0
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        root.addView(lv)
        lvRef = lv

        root.addView(View(this).apply {
            setBackgroundColor(Color.parseColor("#55C89B3C"))
            layoutParams = LinearLayout.LayoutParams(-1,1).apply { setMargins(0,6,0,6) }
        })

        // 결과
        val resLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1,-2)
        }
        val tvHdr = TextView(this).apply {
            textSize = 13f; setTextColor(Color.parseColor("#C89B3C"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setBackgroundColor(Color.parseColor("#1E1E3A")); setPadding(10,8,10,8)
            layoutParams = LinearLayout.LayoutParams(-1,-2).apply { setMargins(0,0,0,4) }
        }
        val tvCnt = TextView(this).apply {
            textSize = 12f; setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#191930")); setPadding(10,6,10,6)
            layoutParams = LinearLayout.LayoutParams(-1,-2).apply { setMargins(0,0,0,4) }
        }
        val tvRsn = TextView(this).apply {
            textSize = 11f; setTextColor(Color.parseColor("#DDDDDD"))
            setBackgroundColor(Color.parseColor("#141428")); setPadding(10,6,10,6)
            layoutParams = LinearLayout.LayoutParams(-1,-2)
        }
        resLayout.addView(tvHdr); resLayout.addView(tvCnt); resLayout.addView(tvRsn)
        root.addView(resLayout)

        // 멤버 변수에 저장
        resLayoutRef = resLayout
        tvHdrRef = tvHdr; tvCntRef = tvCnt; tvRsnRef = tvRsn

        // 검색 리스너
        et.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) {
                searchText = s?.toString()?.trim() ?: ""
                updateList()
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })

        // 리스트 클릭
        lv.setOnItemClickListener { _, _, pos, _ ->
            if (pos < filteredList.size) {
                val c = filteredList[pos]
                tvHdrRef?.text = "${c.emoji} ${c.name}  ·  ${c.positionDetail}"
                tvCntRef?.text = "⚔ ${c.counter1}    ⚔ ${c.counter2}"
                tvRsnRef?.text = c.reason
                resLayoutRef?.visibility = View.VISIBLE
            }
        }

        updateList()
        panelView = root
        try { wm.addView(root, p) }
        catch (e: Exception) { Toast.makeText(this, "패널추가오류: ${e.message}", Toast.LENGTH_LONG).show() }
    }

    private fun refreshPosBtns() {
        val positions = listOf("전체","탑","정글","미드","원딜","서폿")
        posBtnList.forEachIndexed { i, btn ->
            val selected = positions[i] == filterPos
            btn.setBackgroundColor(if (selected) Color.parseColor("#C89B3C") else Color.parseColor("#191930"))
            btn.setTextColor(if (selected) Color.parseColor("#0D0D1A") else Color.parseColor("#AAAAAA"))
        }
    }

    private fun updateList() {
        val lv = lvRef ?: return
        filteredList = ChampionRepository.all.values.filter {
            (filterPos == "전체" || it.position.contains(filterPos)) &&
            (searchText.isEmpty() || it.name.contains(searchText))
        }.sortedBy { it.name }

        lv.adapter = object : ArrayAdapter<ChampionInfo>(this, 0, filteredList) {
            override fun getView(pos: Int, cv: View?, parent: ViewGroup): View {
                val row = (cv as? LinearLayout) ?: LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(8,10,8,10)
                }
                val item = getItem(pos) ?: return row
                row.removeAllViews()
                row.addView(TextView(context).apply {
                    text = item.emoji; textSize = 18f
                    layoutParams = LinearLayout.LayoutParams(40,-2).apply { setMargins(0,0,8,0) }
                })
                row.addView(TextView(context).apply {
                    text = item.name; textSize = 13f; setTextColor(Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(0,-2,1f)
                })
                row.addView(TextView(context).apply {
                    text = item.position; textSize = 10f; setTextColor(Color.parseColor("#888888"))
                })
                return row
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        btnView?.let { runCatching { wm.removeView(it) } }
        panelView?.let { runCatching { wm.removeView(it) } }
    }
}
