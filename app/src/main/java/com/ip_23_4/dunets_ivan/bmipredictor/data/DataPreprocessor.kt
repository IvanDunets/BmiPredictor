package com.ip_23_4.dunets_ivan.bmipredictor.data

class DataPreprocessor {

    // константи з Google Colab (mean_ і scale_)
    private val ageMean = 24.44905213f
    private val ageStd = 6.48428736f

    private val fafMean = 1.00421801f
    private val fafStd = 0.83947067f

    private val ch2oMean = 2.00622038f
    private val ch2oStd = 0.60937652f

    private val ncpMean = 2.6859064f
    private val ncpStd = 0.78235745f

    fun preprocess(
        gender: String,
        familyHistoryWithOverweight: String,
        age: Float,
        faf: Float,
        ch2o: Float,
        ncp: Float
    ): FloatArray {
        // 1. Стандартизація числова (StandardScaler)
        val scaledAge = (age - ageMean) / ageStd
        val scaledFaf = (faf - fafMean) / fafStd
        val scaledCh2o = (ch2o - ch2oMean) / ch2oStd
        val scaledNcp = (ncp - ncpMean) / ncpStd

        // 2. Кодування категоріальних ознак (OneHotEncoder)
        val genderCleaned = gender.lowercase().trim()
        val genderMaleEncoded = if (genderCleaned == "male") 1.0f else 0.0f

        val historyCleaned = familyHistoryWithOverweight.lowercase().trim()
        val familyHistoryEncoded = if (historyCleaned == "yes") 1.0f else 0.0f

        // 3. Збираємо все в масив у ТОЧНОМУ порядку, як вивів твій Colab
        return floatArrayOf(
            scaledAge,
            scaledFaf,
            scaledCh2o,
            scaledNcp,
            genderMaleEncoded,
            familyHistoryEncoded
        )
    }
}