package pl.mawi.TeleTurniej.UI

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import pl.mawi.TeleTurniej.R

// Tymczasowy ekran: sam napis na środku. Zastąpimy go prawdziwymi ekranami.
class PlaceholderFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        return TextView(requireContext()).apply {
            text = getString(R.string.placeholder_text)
            gravity = Gravity.CENTER
            textSize = 18f
        }
    }
}