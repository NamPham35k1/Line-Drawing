package com.romanticstickers.love.stickers.wasticker.couple.ui.settings

import android.app.Dialog
import android.content.Context
import android.view.ViewGroup
import android.view.Window
import androidx.core.graphics.drawable.toDrawable
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.audio.GameAudio

/**
 * "Are you still there?" dialog (Figma 4.05), shown after a spell of inactivity.
 *   StillThereDialog(this) { /* resume */ }.show()
 */
class StillThereDialog(
    context: Context,
    private val onContinue: () -> Unit
) : Dialog(context, R.style.CustomAlertDialog) {

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(R.layout.dialog_still_there)
        window?.apply {
            setBackgroundDrawable(0x00000000.toDrawable())
            setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setDimAmount(0.7f)
        }
        setCancelable(false)
        findViewById<android.view.View>(R.id.btnYes).setOnClickListener {
            GameAudio.playClick()
            dismiss()
            onContinue()
        }
    }
}
