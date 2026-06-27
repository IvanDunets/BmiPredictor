package com.ip_23_4.dunets_ivan.bmipredictor

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.ip_23_4.dunets_ivan.bmipredictor.data.BmiClassifier
import com.ip_23_4.dunets_ivan.bmipredictor.data.DataPreprocessor

class MainActivity : AppCompatActivity() {

    private lateinit var preprocessor: DataPreprocessor
    private lateinit var classifier: BmiClassifier
    private lateinit var database: AppDatabase

    private var lastCalculatedBmi: String = ""
    private var lastAiPrediction: String = ""

    // НОВЕ: Змінна для відстеження режиму редагування (-1 означає новий запис)
    private var editingRecordId: Int = -1

    private val bmiCategories = arrayOf(
        "Недостатня вага (Insufficient Weight)",
        "Нормальна вага (Normal Weight)",
        "Ожиріння тип I (Obesity Type I)",
        "Ожиріння тип II (Obesity Type II)",
        "Ожиріння тип III (Obesity Type III)",
        "Надмірна вага рівень I (Overweight Level I)",
        "Надмірна вага рівень II (Overweight Level II)"
    )

    // Елементи інтерфейсу робимо глобальними для доступу з різних методів
    private lateinit var etName: EditText
    private lateinit var etHeight: EditText
    private lateinit var etWeight: EditText
    private lateinit var btnSave: Button
    private lateinit var tvResult: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        preprocessor = DataPreprocessor()
        classifier = BmiClassifier(this)
        database = AppDatabase.getDatabase(this)

        etName = findViewById(R.id.etName)
        val spGender = findViewById<Spinner>(R.id.spGender)
        val spFamilyHistory = findViewById<Spinner>(R.id.spFamilyHistory)
        val spAge = findViewById<Spinner>(R.id.spAge)
        val spFaf = findViewById<Spinner>(R.id.spFaf)
        val spCh2o = findViewById<Spinner>(R.id.spCh2o)
        val spNcp = findViewById<Spinner>(R.id.spNcp)

        etHeight = findViewById(R.id.etHeight)
        etWeight = findViewById(R.id.etWeight)

        val btnPredict = findViewById<Button>(R.id.btnPredict)
        btnSave = findViewById(R.id.btnSave)
        val btnOpenHistory = findViewById<Button>(R.id.btnOpenHistory)
        tvResult = findViewById(R.id.tvResult)

        val spinnerStyle = R.layout.spinner_item
        val dropdownStyle = android.R.layout.simple_spinner_dropdown_item

        spGender.adapter = ArrayAdapter(this, spinnerStyle, arrayOf("Male", "Female")).apply { setDropDownViewResource(dropdownStyle) }
        spFamilyHistory.adapter = ArrayAdapter(this, spinnerStyle, arrayOf("yes", "no")).apply { setDropDownViewResource(dropdownStyle) }
        spAge.adapter = ArrayAdapter(this, spinnerStyle, (14..99).map { it.toString() }.toTypedArray()).apply { setDropDownViewResource(dropdownStyle) }
        spFaf.adapter = ArrayAdapter(this, spinnerStyle, arrayOf("0.0", "1.0", "2.0", "3.0")).apply { setDropDownViewResource(dropdownStyle) }
        spCh2o.adapter = ArrayAdapter(this, spinnerStyle, arrayOf("1.0", "2.0", "3.0")).apply { setDropDownViewResource(dropdownStyle) }
        spNcp.adapter = ArrayAdapter(this, spinnerStyle, arrayOf("1.0", "2.0", "3.0", "4.0")).apply { setDropDownViewResource(dropdownStyle) }

        // Перевіряємо, чи прийшли дані для редагування при першому запуску
        checkIntentForData(intent)

        btnOpenHistory.setOnClickListener {
            val intent = Intent(this, HistoryActivity::class.java)
            startActivity(intent)
        }

        btnPredict.setOnClickListener {
            try {
                fun String.toSafeFloat(): Float = this.trim().replace(',', '.').toFloat()

                val heightCm = etHeight.text.toString().toSafeFloat()
                val weightKg = etWeight.text.toString().toSafeFloat()

                if (heightCm <= 0 || heightCm > 240f) {
                    tvResult.text = "Помилка: Зріст повинен бути від 1 до 240 см!"
                    btnSave.visibility = Button.GONE
                    return@setOnClickListener
                }
                if (weightKg <= 0 || weightKg > 250f) {
                    tvResult.text = "Помилка: Вага повинна бути від 1 до 250 кг!"
                    btnSave.visibility = Button.GONE
                    return@setOnClickListener
                }

                val gender = spGender.selectedItem.toString()
                val familyHistory = spFamilyHistory.selectedItem.toString()
                val age = spAge.selectedItem.toString().toFloat()
                val faf = spFaf.selectedItem.toString().toFloat()
                val ch2o = spCh2o.selectedItem.toString().toFloat()
                val ncp = spNcp.selectedItem.toString().toFloat()

                val heightMeters = heightCm / 100.0
                val calculatedBmi = weightKg / (heightMeters * heightMeters)
                lastCalculatedBmi = String.format("%.2f", calculatedBmi)

                val processedData = preprocessor.preprocess(
                    gender = gender, familyHistoryWithOverweight = familyHistory,
                    age = age, faf = faf, ch2o = ch2o, ncp = ncp
                )

                val classIndex = classifier.classify(processedData)

                if (classIndex in bmiCategories.indices) {
                    lastAiPrediction = bmiCategories[classIndex]
                    tvResult.text = "ІМТ: $lastCalculatedBmi\nПрогноз мережі: $lastAiPrediction"
                    btnSave.visibility = Button.VISIBLE
                } else {
                    tvResult.text = "ІМТ: $lastCalculatedBmi\nПомилка мережі (код $classIndex)"
                    btnSave.visibility = Button.GONE
                }

            } catch (e: Exception) {
                tvResult.text = "Будь ласка, вкажіть зріст та вагу у правильному форматі!"
                btnSave.visibility = Button.GONE
                e.printStackTrace()
            }
        }

        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "Будь ласка, введіть ім'я пацієнта для збереження!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            try {
                fun String.toSafeFloat(): Float = this.trim().replace(',', '.').toFloat()
                val heightCm = etHeight.text.toString().toSafeFloat()
                val weightKg = etWeight.text.toString().toSafeFloat()

                if (editingRecordId == -1) {
                    // Звичайне створення нового запису
                    val record = BmiRecord(
                        name = name, height = heightCm, weight = weightKg,
                        bmiValue = lastCalculatedBmi, aiPrediction = lastAiPrediction
                    )
                    database.bmiDao().insertRecord(record)
                    Toast.makeText(this, "Запис для пацієнта '$name' успішно збережено!", Toast.LENGTH_SHORT).show()
                } else {
                    // ОНОВЛЕННЯ ІСНУЮЧОГО ЗАПИСУ
                    val updatedRecord = BmiRecord(
                        id = editingRecordId,
                        name = name, height = heightCm, weight = weightKg,
                        bmiValue = lastCalculatedBmi, aiPrediction = lastAiPrediction,
                        timestamp = System.currentTimeMillis() // Оновлюємо час редагування
                    )
                    database.bmiDao().updateRecord(updatedRecord)
                    Toast.makeText(this, "Запис для пацієнта '$name' успішно оновлено!", Toast.LENGTH_SHORT).show()

                    // Скидаємо режим редагування
                    editingRecordId = -1
                    btnSave.text = "💾 Зберегти в журнал"
                    btnSave.setBackgroundColor(android.graphics.Color.parseColor("#2ECC71"))
                }

                // Очищаємо екран
                etName.text.clear()
                etHeight.text.clear()
                etWeight.text.clear()
                tvResult.text = "Введіть дані та натисніть кнопку вище"
                btnSave.visibility = Button.GONE

            } catch (e: Exception) {
                Toast.makeText(this, "Помилка при збереженні даних!", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        }
    }

    // Ловимо дані, якщо MainActivity вже була запущена
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        checkIntentForData(intent)
    }

    // Функція відновлення даних у полях введення
    private fun checkIntentForData(intent: Intent?) {
        if (intent != null && intent.hasExtra("RECORD_ID")) {
            editingRecordId = intent.getIntExtra("RECORD_ID", -1)
            val name = intent.getStringExtra("RECORD_NAME") ?: ""
            val height = intent.getFloatExtra("RECORD_HEIGHT", 0f)
            val weight = intent.getFloatExtra("RECORD_WEIGHT", 0f)

            // Заповнюємо поля даними для підкоректування
            etName.setText(name)
            etHeight.setText(height.toInt().toString())
            etWeight.setText(weight.toInt().toString())

            // Змінюємо вигляд кнопки збереження під режим редагування
            btnSave.text = "🔄 Оновити дані в журналі"
            btnSave.setBackgroundColor(android.graphics.Color.parseColor("#3498DB")) // Синій колір
            btnSave.visibility = Button.VISIBLE

            tvResult.text = "Дані пацієнта '$name' завантажено.\nПідкоректуйте параметри та натисніть спочатку 'Розрахувати показники', а потім 'Оновити дані'."
            Toast.makeText(this, "Режим редагування: дані завантажено!", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        classifier.close()
        super.onDestroy()
    }
}