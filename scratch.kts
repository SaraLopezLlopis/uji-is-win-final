import java.io.File
import javax.imageio.ImageIO
import java.awt.Color

fun main() {
    val dir = File("app/src/main/assets/images")
    val files = listOf("alice.png", "bob.png")
    
    for (name in files) {
        val file = File(dir, name)
        if (file.exists()) {
            val img = ImageIO.read(file)
            if (img != null) {
                println("$name: ${img.width}x${img.height}")
                
                // Sample some pixels to find predominant color
                var r = 0L; var g = 0L; var b = 0L; var count = 0
                for (x in 0 until img.width step 10) {
                    for (y in 0 until img.height step 10) {
                        val color = Color(img.getRGB(x, y), true)
                        if (color.alpha > 50) {
                            r += color.red
                            g += color.green
                            b += color.blue
                            count++
                        }
                    }
                }
                if (count > 0) {
                    println("  Avg Color: RGB(${r/count}, ${g/count}, ${b/count})")
                }
            } else {
                println("$name: Failed to decode")
            }
        } else {
            println("$name: Not found")
        }
    }
}
main()
