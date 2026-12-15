package com.carbonlift.app.ui.components

import android.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.core.graphics.PathParser
import com.carbonlift.app.data.model.MuscleGroup

/**
 * Contours in muscle_anatomy.png pixel coordinates. Each path follows the left side of
 * one figure. Reflect around its midline and let the texture alpha trim the silhouette.
 */
internal object MuscleRegions {
    const val FRONT = 345f
    const val BACK = 914f

    private fun pair(axis: Float, contour: String): Path {
        val left = PathParser.createPathFromPathData(contour)
        val reflection = Matrix().apply { setScale(-1f, 1f, axis, 0f) }
        return android.graphics.Path(left).apply { addPath(left, reflection) }.asComposePath()
    }

    private fun front(contour: String) = pair(FRONT, contour)
    private fun back(contour: String) = pair(BACK, contour)

    val anterior = mapOf(
        MuscleGroup.NECK to front(
            "M296 132 Q317 167 345 160 L345 217 Q326 185 318 155 " +
                "Q321 185 338 217 L312 211 Q286 187 296 132 Z"
        ),
        MuscleGroup.TRAPS to front(
            "M219 209 Q260 184 296 164 Q290 189 311 211 Q258 204 219 209 Z"
        ),
        MuscleGroup.SHOULDERS to front(
            "M158 296 Q147 188 269 216 Q242 241 223 288 Q191 302 180 334 Z"
        ),
        MuscleGroup.CHEST to front(
            "M344 287 Q344 327 284 328 Q239 328 225 284 Q245 221 316 219 " +
                "Q342 220 343 243 Z"
        ),
        MuscleGroup.BICEPS to front(
            "M224 293 C197 302 184 323 178 347 Q161 399 178 429 " +
                "C216 414 238 331 224 293 Z"
        ),
        MuscleGroup.TRICEPS to front(
            "M164 308 Q178 328 176 343 Q166 379 167 391 L141 406 Q139 346 164 308 Z"
        ),
        MuscleGroup.FOREARMS to front(
            "M166 392 L177 433 L207 411 C207 470 165 532 148 586 L106 579 " +
                "Q109 440 139 405 Z"
        ),
        MuscleGroup.ABDOMINALS to front(
            "M345 322 C333 313 316 321 299 328 Q270 334 242 313 " +
                "Q266 356 247 381 Q254 424 244 470 Q296 483 322 547 Q332 556 345 556 Z"
        ),
        MuscleGroup.ABDUCTORS to front(
            "M249 478 Q279 484 303 541 Q271 517 254 561 " +
                "C235 593 216 611 199 669 Q216 568 249 478 Z"
        ),
        MuscleGroup.ADDUCTORS to front(
            "M274 559 Q305 599 319 602 L344 637 Q346 689 323 759 " +
                "C324 688 299 614 274 559 Z"
        ),
        MuscleGroup.QUADRICEPS to front(
            "M265 544 Q326 655 322 762 Q317 818 287 842 " +
                "Q253 802 234 836 L223 817 Q189 737 201 667 " +
                "C216 616 245 592 265 544 Z"
        ),
        MuscleGroup.CALVES to front(
            "M217 890 Q228 917 244 955 C263 924 273 899 288 916 " +
                "Q310 972 262 1055 Q256 1016 252 981 Q250 1021 232 1096 Q176 984 217 890 Z"
        )
    )

    val posterior = mapOf(
        MuscleGroup.NECK to back(
            "M866 124 Q891 116 912 121 C909 168 893 174 851 185 Q872 167 866 124 Z"
        ),
        MuscleGroup.TRAPS to back(
            "M914 137 Q911 172 881 182 L807 209 C874 217 886 258 880 312 " +
                "Q907 344 914 384 Z"
        ),
        MuscleGroup.SHOULDERS to back(
            "M731 319 C722 226 801 189 853 225 C833 294 774 258 731 319 Z"
        ),
        MuscleGroup.UPPER_BACK to back(
            "M790 279 C821 268 841 264 854 226 Q885 249 878 314 " +
                "Q809 339 790 279 Z"
        ),
        MuscleGroup.LATS to back(
            "M791 289 Q819 334 878 315 Q899 342 908 364 " +
                "Q883 392 864 438 Q822 427 812 399 Q790 357 791 289 Z"
        ),
        MuscleGroup.LOWER_BACK to back(
            "M914 383 L910 366 Q883 394 865 439 Q837 433 822 415 " +
                "L816 478 C868 472 890 504 914 540 Z"
        ),
        MuscleGroup.TRICEPS to back(
            "M789 281 Q809 342 778 404 L749 382 L718 396 Q711 315 789 281 Z"
        ),
        MuscleGroup.FOREARMS to back(
            "M718 394 Q735 366 758 355 Q761 397 777 405 " +
                "Q757 491 713 599 L673 596 Q682 441 718 394 Z"
        ),
        MuscleGroup.GLUTES to back(
            "M914 542 Q883 490 825 518 Q788 539 818 629 L805 656 " +
                "C862 604 903 634 914 581 Z"
        ),
        MuscleGroup.ABDUCTORS to back(
            "M821 480 Q869 476 897 519 Q844 493 806 535 Z"
        ),
        MuscleGroup.HAMSTRINGS to back(
            "M915 597 Q884 627 857 628 Q790 642 784 735 " +
                "Q782 802 800 861 Q824 815 862 877 Q903 746 915 597 Z"
        ),
        MuscleGroup.CALVES to back(
            "M788 888 Q824 924 861 876 C876 934 858 1007 839 1033 " +
                "Q823 1025 820 998 Q806 1020 786 1029 Q737 966 788 888 Z"
        )
    )
}
