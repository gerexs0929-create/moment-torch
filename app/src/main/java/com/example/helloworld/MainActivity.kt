package com.example.helloworld

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var cameraManager: CameraManager
    private var cameraId: String? = null
    private var maxStrength: Int = 1
    private var isTorchOn = false
    private var isStrobeOn = false

    private val handler = Handler(Looper.getMainLooper())
    private val strobeRunnable = object : Runnable {
        override fun run() {
            if (!isStrobeOn) return
            turnTorch(!isTorchOn)
            handler.postDelayed(this, 100) // 0.1초
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 화면 꺼짐 방지
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        findCameraWithFlash()

        val root = findViewById<FrameLayout>(R.id.rootLayout)
        val strobeBtn = findViewById<Button>(R.id.btnStrobe)

        // 화면 전체 터치 → 누르고 있는 동안만 켜기
        root.setOnTouchListener { _, event ->
            if (isStrobeOn) return@setOnTouchListener true

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    turnTorch(true)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    turnTorch(false)
                    true
                }
                else -> false
            }
        }

        // 위쪽 작은 스트로브 버튼
        strobeBtn.setOnClickListener {
            isStrobeOn = !isStrobeOn

            if (isStrobeOn) {
                strobeBtn.text = "스트로브 ON"
                turnTorch(false)
                handler.post(strobeRunnable)
            } else {
                strobeBtn.text = "스트로브"
                handler.removeCallbacks(strobeRunnable)
                turnTorch(false)
            }
        }
    }

    private fun findCameraWithFlash() {
        try {
            for (id in cameraManager.cameraIdList) {
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)

                if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    cameraId = id

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val max = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL)
                        if (max != null && max > 1) {
                            maxStrength = max
                        }
                    }
                    return
                }
            }
            Toast.makeText(this, "플래시를 찾을 수 없습니다", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun turnTorch(on: Boolean) {
        if (cameraId == null) return
        try {
            if (on) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrength > 1) {
                    cameraManager.turnOnTorchWithStrengthLevel(cameraId!!, maxStrength)
                } else {
                    cameraManager.setTorchMode(cameraId!!, true)
                }
            } else {
                cameraManager.setTorchMode(cameraId!!, false)
            }
            isTorchOn = on
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onPause() {
        super.onPause()
        isStrobeOn = false
        handler.removeCallbacks(strobeRunnable)
        turnTorch(false)
    }

    override fun onDestroy() {
        super.onDestroy()
        isStrobeOn = false
        handler.removeCallbacks(strobeRunnable)
        turnTorch(false)
    }
}
