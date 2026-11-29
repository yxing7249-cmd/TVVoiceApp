package com.example.tvvoice

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.MotionEvent
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.tvvoice.databinding.ActivityMainBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val REQUEST_RECORD_AUDIO = 1001
        // Gemini 1.5 Flash 端点（稳定且便宜）
        private const val GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 从 SharedPreferences 恢复上次配置
        val prefs = getSharedPreferences("tv_voice", MODE_PRIVATE)
        binding.etTvIp.setText(prefs.getString("tv_ip", "192.168.1.100"))
        binding.etGeminiKey.setText(prefs.getString("gemini_key", ""))
        binding.switchGemini.isChecked = prefs.getBoolean("use_gemini", true)

        checkPermission()
        setupSpeechRecognizer()
        setupListeners()
    }

    private fun checkPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_RECORD_AUDIO
            )
        }
    }

    private fun setupSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            binding.tvStatus.text = "当前设备不支持语音识别"
            binding.micButton.isEnabled = false
            return
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                binding.tvStatus.text = "请开始说话..."
                binding.tvStatus.setTextColor(0xFF22C55E.toInt())
            }

            override fun onBeginningOfSpeech() {
                binding.tvStatus.text = "正在听..."
            }

            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onPartialResults(partialResults: Bundle?) {
                val data = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!data.isNullOrEmpty()) {
                    binding.tvResult.text = data[0]
                }
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                binding.micButton.backgroundTintList =
                    ContextCompat.getColorStateList(this@MainActivity, android.R.color.holo_blue_dark)
                val data = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!data.isNullOrEmpty()) {
                    val text = data[0]
                    binding.tvResult.text = text
                    binding.tvStatus.text = "识别完成"
                    binding.tvStatus.setTextColor(0xFF94A3B8.toInt())

                    // 如果开启了 Gemini，就调用优化
                    if (binding.switchGemini.isChecked && binding.etGeminiKey.text?.isNotBlank() == true) {
                        callGemini(text)
                    }
                } else {
                    binding.tvStatus.text = "未识别到内容"
                }
            }

            override fun onError(error: Int) {
                isListening = false
                binding.micButton.backgroundTintList =
                    ContextCompat.getColorStateList(this@MainActivity, android.R.color.holo_blue_dark)
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "没有匹配结果"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "说话超时"
                    SpeechRecognizer.ERROR_NETWORK -> "网络错误"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "网络超时"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "缺少麦克风权限"
                    else -> "识别错误 ($error)"
                }
                binding.tvStatus.text = msg
                binding.tvStatus.setTextColor(0xFFEF4444.toInt())
            }

            override fun onEndOfSpeech() {
                binding.tvStatus.text = "处理中..."
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun setupListeners() {
        // 按住说话
        binding.micButton.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startListening()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    stopListening()
                    true
                }
                else -> false
            }
        }

        binding.btnSend.setOnClickListener {
            val text = binding.tvResult.text?.toString()?.trim()
            if (text.isNullOrEmpty()) {
                Toast.makeText(this, "没有可发送的内容", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            sendToTv(text)
        }

        binding.btnClear.setOnClickListener {
            binding.tvResult.text = ""
            binding.tvStatus.text = "已清空"
        }

        // 保存配置
        binding.etTvIp.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) saveConfig()
        }
        binding.etGeminiKey.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) saveConfig()
        }
        binding.switchGemini.setOnCheckedChangeListener { _, _ -> saveConfig() }
    }

    private fun startListening() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            checkPermission()
            return
        }
        if (isListening) return
        isListening = true
        binding.micButton.backgroundTintList =
            ContextCompat.getColorStateList(this, android.R.color.holo_red_dark)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        speechRecognizer?.startListening(intent)
    }

    private fun stopListening() {
        if (isListening) {
            speechRecognizer?.stopListening()
            isListening = false
        }
    }

    /** 调用 Gemini 优化语音指令 */
    private fun callGemini(rawText: String) {
        val apiKey = binding.etGeminiKey.text?.toString()?.trim() ?: return
        binding.tvStatus.text = "Gemini 正在优化指令..."
        binding.tvStatus.setTextColor(0xFF3B82F6.toInt())

        lifecycleScope.launch {
            try {
                val optimized = withContext(Dispatchers.IO) {
                    requestGemini(apiKey, rawText)
                }
                binding.tvResult.text = optimized
                binding.tvStatus.text = "Gemini 优化完成，可发送到电视"
                binding.tvStatus.setTextColor(0xFF22C55E.toInt())
            } catch (e: Exception) {
                binding.tvStatus.text = "Gemini 调用失败: ${e.message}"
                binding.tvStatus.setTextColor(0xFFEF4444.toInt())
                // 失败时保留原始识别结果
            }
        }
    }

    private fun requestGemini(apiKey: String, userText: String): String {
        val prompt = """
            你是一个智能电视语音助手。用户通过语音说了下面这句话，请把它整理成简洁、准确、适合在电视上直接输入或执行的指令。
            要求：
            1. 只返回最终指令文字，不要解释，不要加引号。
            2. 如果是搜索电影/剧集，尽量补全常见名称。
            3. 如果是控制指令（音量、换台、打开App等），保持简短清晰。
            4. 如果只是普通文字输入，保持原意并稍微润色语法。
            
            用户说的话：$userText
        """.trimIndent()

        val json = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            }))
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.3)
                put("maxOutputTokens", 256)
            })
        }

        val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("$GEMINI_URL?key=$apiKey")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("HTTP ${response.code}: ${response.body?.string()?.take(200)}")
            }
            val respJson = JSONObject(response.body!!.string())
            val candidates = respJson.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                throw Exception("无有效回复")
            }
            val content = candidates.getJSONObject(0).getJSONObject("content")
            val parts = content.getJSONArray("parts")
            return parts.getJSONObject(0).getString("text").trim()
        }
    }

    /** 发送文字到电视（兼容 TVRemoteIME 默认接口） */
    private fun sendToTv(text: String) {
        val ip = binding.etTvIp.text?.toString()?.trim()
        if (ip.isNullOrEmpty()) {
            Toast.makeText(this, "请先填写电视 IP", Toast.LENGTH_SHORT).show()
            return
        }

        binding.tvStatus.text = "正在发送到电视..."
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    // TVRemoteIME 常见接口：http://ip:9978/?text=xxx
                    val encoded = URLEncoder.encode(text, "UTF-8")
                    val url = "http://$ip:9978/?text=$encoded"
                    val request = Request.Builder().url(url).get().build()
                    client.newCall(request).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            // 尝试备用端口或接口
                            val url2 = "http://$ip:9978/input?text=$encoded"
                            val req2 = Request.Builder().url(url2).get().build()
                            client.newCall(req2).execute().close()
                        }
                    }
                }
                binding.tvStatus.text = "已发送到电视 ✓"
                binding.tvStatus.setTextColor(0xFF22C55E.toInt())
                Snackbar.make(binding.root, "发送成功", Snackbar.LENGTH_SHORT).show()
            } catch (e: Exception) {
                binding.tvStatus.text = "发送失败: ${e.message}"
                binding.tvStatus.setTextColor(0xFFEF4444.toInt())
                Toast.makeText(this@MainActivity, "发送失败，请检查IP和电视端服务", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveConfig() {
        getSharedPreferences("tv_voice", MODE_PRIVATE).edit().apply {
            putString("tv_ip", binding.etTvIp.text?.toString())
            putString("gemini_key", binding.etGeminiKey.text?.toString())
            putBoolean("use_gemini", binding.switchGemini.isChecked)
            apply()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer?.destroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_RECORD_AUDIO) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "麦克风权限已授予", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "需要麦克风权限才能使用语音输入", Toast.LENGTH_LONG).show()
            }
        }
    }
}
