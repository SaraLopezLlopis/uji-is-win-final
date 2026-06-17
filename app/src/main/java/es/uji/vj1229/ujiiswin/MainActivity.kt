package es.uji.vj1229.ujiiswin

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import es.uji.vj1229.ujiiswin.databinding.ActivityMainBinding
import es.uji.vj1229.ujiiswin.design.DesignActivity
import es.uji.vj1229.ujiiswin.play.PlayActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        try {
            assets.open("images/play.png").use { stream ->
                val bitmap = android.graphics.BitmapFactory.decodeStream(stream)
                binding.playButton.setImageBitmap(bitmap)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        binding.playButton.setOnClickListener {
            startActivity(Intent(this, PlayActivity::class.java))
        }
        binding.designButton.setOnClickListener {
            startActivity(Intent(this, DesignActivity::class.java))
        }
    }
}
