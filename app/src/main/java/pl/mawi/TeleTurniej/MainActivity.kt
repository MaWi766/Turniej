package pl.mawi.TeleTurniej

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import pl.mawi.TeleTurniej.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Zamienia plik activity_main.xml na prawdziwe widoki i pokazuje je w oknie.
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Nowe wersje Androida rysują aplikację POD paskiem stanu i paskiem nawigacji.
        // Tu dodajemy do całego układu margines o wysokość tych pasków, żeby nic nie było zasłonięte.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // Łączy dolne menu z mapą ekranów: klik w przycisk = otwarcie ekranu o tym samym id.
        val navHost = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        binding.bottomNav.setupWithNavController(navHost.navController)
    }
}