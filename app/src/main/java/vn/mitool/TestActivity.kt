package vn.mitool

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.widget.TextView

class TestActivity : BaseActivity(), SensorEventListener {
    private var sensorText: TextView? = null
    private val values = linkedMapOf<String, String>()
    private lateinit var sm: SensorManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sm = getSystemService(SensorManager::class.java)
        when (intent.getStringExtra("mode")) {
            "colors" -> { setContentView(ColorView(this)); fullscreen() }
            "touch" -> { setContentView(TouchView(this)); fullscreen() }
            else -> menu()
        }
    }

    private fun fullscreen() = window.insetsController?.hide(WindowInsets.Type.systemBars())

    private fun menu() {
        val col = Ui.page(this, "Test máy")
        val c = Ui.card(this, "Kiểm tra", "Màn hình: chạm để đổi màu, tìm điểm chết/ám màu. Cảm ứng: vẽ kín màn hình. Bấm Back để thoát.")
        c.addView(Ui.button(this, "Test màn hình", Ui.ORANGE) {
            startActivity(Intent(this, TestActivity::class.java).putExtra("mode", "colors"))
        })
        c.addView(Ui.button(this, "Test cảm ứng", Ui.ORANGE) {
            startActivity(Intent(this, TestActivity::class.java).putExtra("mode", "touch"))
        })
        c.addView(Ui.button(this, "Test loa (3 giây)", Ui.TEAL) { testSpeaker() })
        c.addView(Ui.button(this, "Test rung", Ui.TEAL) { testVibrate() })
        col.addView(c)

        val s = Ui.card(this, "Cảm biến", "Nghiêng máy, che phần trên màn hình, đổi độ sáng để xem số thay đổi.")
        sensorText = Ui.text(this, "Đang đọc…", 14f, Ui.TEXT).apply { setPadding(0, Ui.dp(context, 10), 0, 0) }
        s.addView(sensorText)
        col.addView(s)
    }

    private fun testSpeaker() {
        val r = RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
        if (r == null) { toast("Không phát được nhạc chuông"); return }
        r.play()
        Handler(Looper.getMainLooper()).postDelayed({ r.stop() }, 3000)
    }

    private fun testVibrate() {
        val v: Vibrator = if (Build.VERSION.SDK_INT >= 31)
            getSystemService(VibratorManager::class.java).defaultVibrator
        else @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)
        v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400), -1))
    }

    override fun onResume() {
        super.onResume()
        if (sensorText == null) return
        listOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_PROXIMITY, Sensor.TYPE_LIGHT, Sensor.TYPE_GYROSCOPE)
            .forEach { t -> sm.getDefaultSensor(t)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) } }
    }

    override fun onPause() { super.onPause(); sm.unregisterListener(this) }

    override fun onSensorChanged(e: SensorEvent) {
        val name = when (e.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> "Gia tốc"
            Sensor.TYPE_PROXIMITY -> "Tiệm cận"
            Sensor.TYPE_LIGHT -> "Ánh sáng"
            Sensor.TYPE_GYROSCOPE -> "Con quay"
            else -> return
        }
        values[name] = e.values.take(if (e.values.size >= 3 && e.sensor.type in listOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE)) 3 else 1)
            .joinToString("  ") { "%.1f".format(it) }
        sensorText?.text = values.entries.joinToString("\n") { "${it.key}: ${it.value}" }
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}

    /** Chạm để đổi màu, hết màu thì thoát. */
    private class ColorView(ctx: Context) : View(ctx) {
        private val colors = intArrayOf(Color.RED, Color.GREEN, Color.BLUE, Color.WHITE, Color.BLACK, Color.GRAY)
        private var i = 0
        init { setBackgroundColor(colors[0]) }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.action == MotionEvent.ACTION_UP) {
                i++
                if (i >= colors.size) (context as? android.app.Activity)?.finish()
                else setBackgroundColor(colors[i])
            }
            return true
        }
    }

    /** Vẽ theo ngón tay, hỗ trợ nhiều ngón. */
    private class TouchView(ctx: Context) : View(ctx) {
        private val paths = HashMap<Int, Path>()
        private val done = ArrayList<Path>()
        private val paint = Paint().apply {
            color = Color.CYAN; strokeWidth = 18f; style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND; isAntiAlias = true
        }
        init { setBackgroundColor(Color.BLACK) }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                    val idx = e.actionIndex
                    paths[e.getPointerId(idx)] = Path().apply { moveTo(e.getX(idx), e.getY(idx)) }
                }
                MotionEvent.ACTION_MOVE -> for (k in 0 until e.pointerCount)
                    paths[e.getPointerId(k)]?.lineTo(e.getX(k), e.getY(k))
                MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                    paths.remove(e.getPointerId(e.actionIndex))?.let { done.add(it) }
                }
            }
            invalidate(); return true
        }
        override fun onDraw(c: Canvas) {
            done.forEach { c.drawPath(it, paint) }
            paths.values.forEach { c.drawPath(it, paint) }
        }
    }
}
