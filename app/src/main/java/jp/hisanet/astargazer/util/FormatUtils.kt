package jp.hisanet.astargazer.util

import java.util.Locale

object FormatUtils {
    val EXPOSURE_TIMES_SECONDS = listOf(0.25, 0.5, 1.0, 2.0, 4.0, 8.0, 15.0, 30.0)

    val formatExposureSeconds: (Double) -> String = { seconds ->
        if (seconds % 1.0 == 0.0) {
            "${seconds.toInt()}秒"
        } else {
            String.format(Locale.JAPAN, "%.2f秒", seconds)
        }
    }
}
