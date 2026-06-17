package es.uji.vj1229.ujiiswin.design

import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.LinearLayout
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import es.uji.vj1229.ujiiswin.R

class LevelDimensionsDialog : DialogFragment() {

    private val viewModel: DesignViewModel by activityViewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val ctx = requireContext()
        val inflater = LayoutInflater.from(ctx)
        val view = inflater.inflate(R.layout.dialog_level_dimensions, null) as LinearLayout
        val rowsEdit = view.findViewById<EditText>(R.id.rowsEdit)
        val colsEdit = view.findViewById<EditText>(R.id.colsEdit)

        val builder = AlertDialog.Builder(ctx)
            .setTitle(R.string.dialog_dimensions_title)
            .setView(view)
            .setPositiveButton(R.string.ok) { _, _ ->
                val r = rowsEdit.text.toString().toIntOrNull() ?: return@setPositiveButton
                val c = colsEdit.text.toString().toIntOrNull() ?: return@setPositiveButton
                viewModel.onNewLevelDimensions(r, c)
            }
            .setNegativeButton(R.string.cancel, null)
        val dialog = builder.create()
        dialog.setOnShowListener {
            val okBtn = dialog.getButton(DialogInterface.BUTTON_POSITIVE)
            okBtn.isEnabled = false
            val watcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val r = rowsEdit.text.toString().toIntOrNull()
                    val c = colsEdit.text.toString().toIntOrNull()
                    okBtn.isEnabled = r != null && c != null &&
                        r in DesignViewModel.MIN_ROWS..DesignViewModel.MAX_ROWS &&
                        c in DesignViewModel.MIN_COLS..DesignViewModel.MAX_COLS
                }
            }
            rowsEdit.addTextChangedListener(watcher)
            colsEdit.addTextChangedListener(watcher)
        }
        return dialog
    }
}
