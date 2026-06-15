package com.noirgroove.wildriftcounter

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CircleCrop
import com.bumptech.glide.request.RequestOptions
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class MainActivity : AppCompatActivity() {

    private lateinit var etSearch: EditText
    private lateinit var cgPosition: ChipGroup
    private lateinit var lvChampions: ListView
    private lateinit var layoutPlaceholder: View
    private lateinit var layoutResult: View
    private lateinit var ivResultChamp: ImageView
    private lateinit var tvResultEmoji: TextView
    private lateinit var tvResultName: TextView
    private lateinit var tvResultPos: TextView
    private lateinit var tvCounter1: TextView
    private lateinit var tvCounter2: TextView
    private lateinit var tvReason: TextView
    private lateinit var btnOverlay: Button

    private var filterPos = "전체"
    private var searchText = ""
    private var filteredList: List<ChampionInfo> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_main)
            bindViews()
            buildPositionChips()
            updateList()
            setupSearch()
            setupListClick()
            setupOverlayButton()
        } catch (e: Exception) {
            Toast.makeText(this, "ERROR: ${e.javaClass.simpleName}: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun bindViews() {
        etSearch          = findViewById(R.id.etSearch)
        cgPosition        = findViewById(R.id.cgPosition)
        lvChampions       = findViewById(R.id.lvChampions)
        layoutPlaceholder = findViewById(R.id.layoutPlaceholder)
        layoutResult      = findViewById(R.id.layoutResult)
        ivResultChamp     = findViewById(R.id.ivResultChamp)
        tvResultEmoji     = findViewById(R.id.tvResultEmoji)
        tvResultName      = findViewById(R.id.tvResultName)
        tvResultPos       = findViewById(R.id.tvResultPos)
        tvCounter1        = findViewById(R.id.tvCounter1)
        tvCounter2        = findViewById(R.id.tvCounter2)
        tvReason          = findViewById(R.id.tvReason)
        btnOverlay        = findViewById(R.id.btnOverlay)
    }

    private fun chipColors(checked: Int, normal: Int) = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
        intArrayOf(checked, normal)
    )

    private fun buildPositionChips() {
        val gold = Color.parseColor("#C89B3C")
        val bg   = Color.parseColor("#191930")
        val dark = Color.parseColor("#0D0D1A")
        val gray = Color.parseColor("#AAAAAA")
        val str  = Color.parseColor("#333355")

        listOf("전체","탑","정글","미드","원딜","서폿").forEach { pos ->
            val chip = Chip(this).apply {
                text = pos; isCheckable = true; isChecked = (pos == "전체")
                setTextColor(chipColors(dark, gray))
                chipBackgroundColor = chipColors(gold, bg)
                chipStrokeColor     = chipColors(gold, str)
                chipStrokeWidth     = 2f
                setOnClickListener {
                    filterPos = pos
                    repeat(cgPosition.childCount) { i ->
                        (cgPosition.getChildAt(i) as? Chip)?.isChecked = false
                    }
                    isChecked = true
                    updateList()
                }
            }
            cgPosition.addView(chip)
        }
    }

    private fun setupSearch() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                searchText = s?.toString()?.trim() ?: ""; updateList()
            }
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        })
    }

    private fun updateList() {
        filteredList = ChampionRepository.all.values.filter { champ ->
            val posMatch  = filterPos == "전체" || champ.position.contains(filterPos)
            val nameMatch = searchText.isEmpty() || champ.name.contains(searchText, ignoreCase = true)
            posMatch && nameMatch
        }.sortedBy { it.name }

        val adapter = object : ArrayAdapter<ChampionInfo>(this, 0, filteredList) {
            override fun getView(pos: Int, cv: View?, parent: ViewGroup): View {
                val v = cv ?: LayoutInflater.from(context).inflate(R.layout.item_champion, parent, false)
                val item = getItem(pos) ?: return v
                v.findViewById<TextView>(R.id.tvItemName).text = item.name
                v.findViewById<TextView>(R.id.tvItemPos).text  = item.position

                val iv = v.findViewById<ImageView>(R.id.ivChampion)
                val url = ChampionImages.getUrl(item.name)
                if (url != null) {
                    Glide.with(context)
                        .load(url)
                        .apply(RequestOptions().transform(CircleCrop()))
                        .placeholder(android.R.drawable.ic_menu_help)
                        .error(android.R.drawable.ic_menu_help)
                        .into(iv)
                } else {
                    iv.setImageResource(android.R.drawable.ic_menu_help)
                }
                return v
            }
        }
        lvChampions.adapter = adapter
    }

    private fun setupListClick() {
        lvChampions.setOnItemClickListener { _, _, pos, _ ->
            if (pos < filteredList.size) showResult(filteredList[pos])
        }
    }

    private fun showResult(champ: ChampionInfo) {
        // 결과 카드 이미지
        val url = ChampionImages.getUrl(champ.name)
        if (url != null) {
            Glide.with(this)
                .load(url)
                .apply(RequestOptions().transform(CircleCrop()))
                .placeholder(android.R.drawable.ic_menu_help)
                .into(ivResultChamp)
            ivResultChamp.visibility = View.VISIBLE
            tvResultEmoji.visibility = View.GONE
        } else {
            ivResultChamp.visibility = View.GONE
            tvResultEmoji.visibility = View.VISIBLE
            tvResultEmoji.text = champ.emoji
        }

        tvResultName.text  = champ.name
        tvResultPos.text   = champ.positionDetail
        tvCounter1.text    = "⚔ ${champ.counter1}"
        tvCounter2.text    = "⚔ ${champ.counter2}"
        tvReason.text      = champ.reason

        if (layoutResult.visibility == View.VISIBLE) {
            layoutResult.alpha = 0f
            layoutResult.animate().alpha(1f).duration = 200
        } else {
            layoutPlaceholder.visibility = View.GONE
            layoutResult.visibility = View.VISIBLE
            layoutResult.alpha = 0f
            layoutResult.animate().alpha(1f).duration = 300
        }
    }

    private fun setupOverlayButton() {
        btnOverlay.setOnClickListener {
            if (Settings.canDrawOverlays(this)) {
                startService(Intent(this, OverlayService::class.java))
                Toast.makeText(this, "⚔ 게임 실행 후 떠있는 버튼을 누르세요!", Toast.LENGTH_SHORT).show()
                moveTaskToBack(true)
            } else {
                startActivityForResult(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
                    1001
                )
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && Settings.canDrawOverlays(this)) {
            startService(Intent(this, OverlayService::class.java))
            moveTaskToBack(true)
        }
    }
}
