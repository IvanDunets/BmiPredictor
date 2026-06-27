package com.ip_23_4.dunets_ivan.bmipredictor.data

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.channels.FileChannel

class BmiClassifier(private val context: Context) {

    private var interpreter: Interpreter? = null
    private var outputClassesCount = 7 // Значення за замовчуванням (буде оновлено автоматично)

    init {
        try {
            val modelBuffer = loadModelFile("bmi_model.tflite")
            interpreter = Interpreter(modelBuffer)

            // Автоматично зчитуємо з моделі, скільки класів вона очікує на виході
            val outputTensorShape = interpreter?.getOutputTensor(0)?.shape()
            if (outputTensorShape != null && outputTensorShape.size > 1) {
                outputClassesCount = outputTensorShape[1]
                Log.d("BMI_AI", "Модель успішно завантажена. Кількість класів на виході: $outputClassesCount")
            }
        } catch (e: Exception) {
            Log.e("BMI_AI", "Помилка ініціалізації моделі", e)
        }
    }

    private fun loadModelFile(modelName: String): java.nio.MappedByteBuffer {
        val fileDescriptor: AssetFileDescriptor = context.assets.openFd(modelName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel: FileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }

    fun classify(inputData: FloatArray): Int {
        if (interpreter == null) return -1

        try {
            Log.d("BMI_DEBUG", "Вхід в TFLite: ${inputData.joinToString(", ")}")

            val inputs = arrayOf(inputData)

            // ВИПРАВЛЕНО: Виділяємо пам'ять під масив імовірностей для всіх класів (наприклад, [1, 7])
            val outputs = Array(1) { FloatArray(outputClassesCount) }

            // Запускаємо нейромережу
            interpreter?.run(inputs, outputs)

            // Отримуємо масив ймовірностей для поточного запису
            val probabilities = outputs[0]
            Log.d("BMI_DEBUG", "Отримані ймовірності з моделі: ${probabilities.joinToString(", ")}")

            // ВИПРАВЛЕНО: Шукаємо індекс класу з найбільшою ймовірністю (аналог np.argmax у Python)
            var maxIndex = 0
            var maxProb = probabilities[0]
            for (i in probabilities.indices) {
                if (probabilities[i] > maxProb) {
                    maxProb = probabilities[i]
                    maxIndex = i
                }
            }

            Log.d("BMI_DEBUG", "Передбачено клас з індексом: $maxIndex (Ймовірність: $maxProb)")
            return maxIndex

        } catch (e: Exception) {
            Log.e("BMI_DEBUG", "Збій моделі", e)
            throw e
        }
    }

    fun close() {
        interpreter?.close()
    }
}