package com.group15.translator.ui.translate

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.group15.translator.R
import com.group15.translator.data.Language
import com.group15.translator.databinding.FragmentTranslateBinding
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Locale

class TranslateFragment : Fragment() {

    private val vm: TranslateViewModel by activityViewModels()
    private var _b: FragmentTranslateBinding? = null
    private val b get() = _b!!

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val voiceLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    val current = b.etInput.text.toString()
                    val merged = if (current.isBlank()) spoken else "$current $spoken"
                    b.etInput.setText(merged)
                    b.etInput.setSelection(merged.length)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(requireContext().applicationContext) { status -> ttsReady = status == TextToSpeech.SUCCESS }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentTranslateBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.btnSource.setOnClickListener { showPicker(true) }
        b.btnTarget.setOnClickListener { showPicker(false) }
        b.btnSwap.setOnClickListener {
            it.animate().rotationBy(180f).setDuration(280).start()
            vm.swap()
        }

        b.etInput.doAfterTextChanged {
            val text = it?.toString().orEmpty()
            b.tvCount.text = getString(R.string.char_count, text.length, MAX_CHARS)
            b.btnClear.visibility = if (text.isEmpty()) View.INVISIBLE else View.VISIBLE
            b.btnTranslate.isEnabled = text.isNotBlank()
            vm.onInputChanged(text)
        }
        b.btnTranslate.setOnClickListener { vm.translateNow() }
        b.btnClear.setOnClickListener { b.etInput.setText("") }
        b.btnPaste.setOnClickListener { pasteFromClipboard() }
        b.btnVoice.setOnClickListener { startVoiceInput() }

        b.btnCopy.setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("translation", b.tvResult.text))
            Toast.makeText(requireContext(), R.string.copied, Toast.LENGTH_SHORT).show()
        }
        b.btnShare.setOnClickListener {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, b.tvResult.text.toString())
            }
            startActivity(Intent.createChooser(send, getString(R.string.share_chooser)))
        }
        b.btnSpeak.setOnClickListener { speak() }
        b.btnFav.setOnClickListener {
            (vm.ui.value as? TranslateUi.Success)?.let { vm.toggleFavorite(it.historyId) }
        }

        observe()
    }

    override fun onResume() {
        super.onResume()
        vm.refreshDownloaded()
    }

    private fun observe() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(vm.source, vm.target) { s, t -> s to t }.collect { (s, t) ->
                        b.btnSource.text = Language.of(s).nameZh
                        b.btnTarget.text = Language.of(t).nameZh
                    }
                }
                launch {
                    // 從紀錄頁回填時，輸入框需要跟著更新
                    vm.input.collect { text ->
                        if (b.etInput.text.toString() != text) {
                            b.etInput.setText(text)
                            b.etInput.setSelection(text.length)
                        }
                    }
                }
                launch {
                    combine(vm.detected, vm.source) { d, s -> d to s }.collect { (d, s) ->
                        val show = s == Language.AUTO && d != null
                        b.tvDetected.isVisible = show
                        if (show) b.tvDetected.text = getString(R.string.detected_format, Language.of(d!!).nameZh)
                    }
                }
                launch { combine(vm.ui, vm.history.items) { ui, items -> ui to items }.collect { (ui, items) -> render(ui, items) } }
            }
        }
    }

    private fun render(ui: TranslateUi, items: List<com.group15.translator.data.HistoryItem>) {
        val busy = ui is TranslateUi.Downloading || ui is TranslateUi.Translating
        b.statusBox.isVisible = busy
        b.tvStatus.setText(if (ui is TranslateUi.Downloading) R.string.status_downloading else R.string.status_translating)
        b.errorBox.isVisible = ui is TranslateUi.Error
        if (ui is TranslateUi.Error) b.tvError.text = ui.message

        // 翻譯中保留上一筆結果以免畫面閃爍；有新結果才更新
        when (ui) {
            is TranslateUi.Success -> {
                b.resultCard.isVisible = true
                b.tvResult.text = ui.text
                b.tvResultLang.text = getString(R.string.result_label) + " · " + Language.of(vm.target.value).nameZh
                val fav = items.firstOrNull { it.id == ui.historyId }?.favorite == true
                b.btnFav.setImageResource(if (fav) R.drawable.ic_star_filled else R.drawable.ic_star)
                b.btnFav.setColorFilter(requireContext().getColor(if (fav) R.color.copper else R.color.copper_deep))
            }
            is TranslateUi.Idle, is TranslateUi.Error -> b.resultCard.isVisible = false
            else -> Unit
        }
    }

    private fun showPicker(isSource: Boolean) {
        if (parentFragmentManager.findFragmentByTag(LanguagePickerBottomSheet.TAG) != null) return
        LanguagePickerBottomSheet.newInstance(isSource).show(parentFragmentManager, LanguagePickerBottomSheet.TAG)
    }

    private fun pasteFromClipboard() {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(requireContext())
        if (text.isNullOrBlank()) {
            Toast.makeText(requireContext(), R.string.paste_empty, Toast.LENGTH_SHORT).show()
            return
        }
        val merged = (b.etInput.text.toString() + text).take(MAX_CHARS)
        b.etInput.setText(merged)
        b.etInput.setSelection(merged.length)
    }

    private fun startVoiceInput() {
        val src = vm.source.value
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_prompt))
            if (src != Language.AUTO) putExtra(RecognizerIntent.EXTRA_LANGUAGE, Language.of(src).locale.toLanguageTag())
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.voice_unavailable, Toast.LENGTH_LONG).show()
        }
    }

    private fun speak() {
        val engine = tts
        if (engine == null || !ttsReady) {
            Toast.makeText(requireContext(), R.string.tts_not_ready, Toast.LENGTH_SHORT).show()
            return
        }
        val lang = Language.of(vm.target.value)
        val availability = engine.isLanguageAvailable(lang.locale)
        if (availability < TextToSpeech.LANG_AVAILABLE) {
            Toast.makeText(requireContext(), getString(R.string.tts_unsupported, lang.nameZh), Toast.LENGTH_LONG).show()
            return
        }
        engine.language = lang.locale
        engine.speak(b.tvResult.text.toString(), TextToSpeech.QUEUE_FLUSH, null, "yi_tts")
    }

    override fun onDestroyView() {
        tts?.stop()
        _b = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    companion object {
        private const val MAX_CHARS = 5000
    }
}
