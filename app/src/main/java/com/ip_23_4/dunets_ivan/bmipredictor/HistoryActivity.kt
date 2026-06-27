package com.ip_23_4.dunets_ivan.bmipredictor

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryActivity : AppCompatActivity() {

    private lateinit var database: AppDatabase
    private lateinit var lvHistory: ListView
    private lateinit var etSearch: EditText

    private var allRecords = listOf<BmiRecord>()
    private var displayedRecords = mutableListOf<BmiRecord>()
    private lateinit var adapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        database = AppDatabase.getDatabase(this)
        lvHistory = findViewById(R.id.lvHistory)
        etSearch = findViewById(R.id.etSearch)

        refreshData()

        adapter = HistoryAdapter(displayedRecords)
        lvHistory.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterHistory(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun refreshData() {
        allRecords = database.bmiDao().getAllRecords()
        displayedRecords.clear()
        val query = etSearch.text.toString()
        if (query.isEmpty()) {
            displayedRecords.addAll(allRecords)
        } else {
            displayedRecords.addAll(database.bmiDao().searchRecordsByName("%$query%"))
        }
    }

    private fun filterHistory(query: String) {
        displayedRecords.clear()
        if (query.isEmpty()) {
            displayedRecords.addAll(allRecords)
        } else {
            val filtered = database.bmiDao().searchRecordsByName("%$query%")
            displayedRecords.addAll(filtered)
        }
        adapter.notifyDataSetChanged()
    }

    private inner class HistoryAdapter(private val list: List<BmiRecord>) : BaseAdapter() {
        override fun getCount(): Int = list.size
        override fun getItem(position: Int): Any = list[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: layoutInflater.inflate(R.layout.history_item, parent, false)
            val record = list[position]

            val tvItemName = view.findViewById<TextView>(R.id.tvItemName)
            val tvItemTime = view.findViewById<TextView>(R.id.tvItemTime)
            val tvItemDetails = view.findViewById<TextView>(R.id.tvItemDetails)
            val tvItemBmi = view.findViewById<TextView>(R.id.tvItemBmi)
            val tvItemPrediction = view.findViewById<TextView>(R.id.tvItemPrediction)
            val tvEdit = view.findViewById<TextView>(R.id.tvEdit)
            val tvDelete = view.findViewById<TextView>(R.id.tvDelete)

            tvItemName.text = "Пацієнт: ${record.name}"
            tvItemDetails.text = "Зріст: ${record.height.toInt()} см  |  Вага: ${record.weight.toInt()} кг"
            tvItemBmi.text = "Розрахований ІМТ: ${record.bmiValue}"
            tvItemPrediction.text = "Прогноз мережі: ${record.aiPrediction}"

            val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
            tvItemTime.text = sdf.format(Date(record.timestamp))

            tvDelete.setOnClickListener {
                AlertDialog.Builder(this@HistoryActivity)
                    .setTitle("Видалення запису")
                    .setMessage("Ви дійсно хочете видалити запис пацієнта ${record.name}?")
                    .setPositiveButton("Так") { _, _ ->
                        database.bmiDao().deleteRecord(record)
                        Toast.makeText(this@HistoryActivity, "Запис видалено", Toast.LENGTH_SHORT).show()
                        refreshData()
                        adapter.notifyDataSetChanged()
                    }
                    .setNegativeButton("Скасувати", null)
                    .show()
            }

            // ВИПРАВЛЕНО: Повертаємо дані на головну сторінку для зміни
            tvEdit.setOnClickListener {
                val intent = Intent(this@HistoryActivity, MainActivity::class.java).apply {
                    putExtra("RECORD_ID", record.id)
                    putExtra("RECORD_NAME", record.name)
                    putExtra("RECORD_HEIGHT", record.height)
                    putExtra("RECORD_WEIGHT", record.weight)
                    // Оскільки інші параметри (стать, вік тощо) обробляються preprocessor-ом,
                    // для повного відновлення спінерів у чистому вигляді, користувач просто вкаже нові параметри,
                    // або ми можемо підкоригувати зріст, вагу та ім'я пацієнта, які є найважливішими.
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                startActivity(intent)
                finish()
            }

            return view
        }
    }
}