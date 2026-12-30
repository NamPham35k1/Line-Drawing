package com.romanticstickers.love.stickers.wasticker.couple.ui.settings

import android.app.Dialog
import android.content.Context
import android.view.ViewGroup
import android.view.Window
import androidx.core.graphics.drawable.toDrawable
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.audio.GameAudio

/**
 * "Taking a break?" dialog (Figma 4.04). Back press / outside tap = stay.
 *   ExitDialog(this, onKeepPlaying = {}, onExit = { finish() }).show()
 */
class ExitDialog(
    context: Context,
    private val onKeepPlaying: () -> Unit = {},
    private val onExit: () -> Unit
) : Dialog(context, R.style.CustomAlertDialog) {

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(R.layout.dialog_exit)
        window?.apply {
            setBackgroundDrawable(0x00000000.toDrawable())
            setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setDimAmount(0.7f)
        }
        setCanceledOnTouchOutside(false)
        findViewById<android.view.View>(R.id.btnKeep).setOnClickListener {
            GameAudio.playClick()
            dismiss()
            onKeepPlaying()
        }
        findViewById<android.view.View>(R.id.btnExit).setOnClickListener {
            GameAudio.playClick()
            dismiss()
            onExit()
        }
        setOnCancelListener { onKeepPlaying() }
    }
}
