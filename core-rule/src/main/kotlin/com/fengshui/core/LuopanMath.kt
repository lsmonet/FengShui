package com.fengshui.core

import kotlin.math.abs

/** 角度工具。全部度数为罗盘磁方位角:北=0,顺时针。 */
object LuopanMath {

    /** 归一化到 [0, 360) */
    fun norm(deg: Double): Double {
        var d = deg % 360.0
        if (d < 0) d += 360.0
        return d
    }

    /** 两角度的最小夹角(0~180),正确处理 350° 与 10° 之间为 20° */
    fun angularDiff(a: Double, b: Double): Double {
        val d = abs(norm(a) - norm(b))
        return if (d > 180.0) 360.0 - d else d
    }

    /** 对宫角度(坐向互换) */
    fun opposite(deg: Double): Double = norm(deg + 180.0)

    /** 环形插值:从 from 出发沿顺时针到 to 的角度差 */
    fun clockwiseSpan(from: Double, to: Double): Double {
        val f = norm(from)
        val t = norm(to)
        return if (t >= f) t - f else t + 360.0 - f
    }
}
