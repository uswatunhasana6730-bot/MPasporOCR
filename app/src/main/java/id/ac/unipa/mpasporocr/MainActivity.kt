package id.ac.unipa.mpasporocr

import android.app.Activity
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class MainActivity : ComponentActivity() {
    private lateinit var preview: ImageView
    private lateinit var nikInput: EditText
    private lateinit var namaInput: EditText
    private lateinit var tempatInput: EditText
    private lateinit var tanggalInput: EditText
    private lateinit var status: TextView
    private var selectedImage: Uri? = null

    private val imagePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            selectedImage = uri
            preview.setImageURI(uri)
            status.text = "Foto KTP berhasil dipilih. Tekan ‘Baca Data KTP’."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 20, 22, 28)
            setBackgroundColor(Color.rgb(246, 249, 252))
        }
        val scroll = ScrollView(this).apply { addView(page) }
        setContentView(scroll)

        val header = TextView(this).apply {
            text = "M-Paspor OCR\nPengisian Data Identitas"
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(20, 24, 20, 24)
            setBackgroundColor(Color.rgb(13, 71, 122))
            gravity = Gravity.CENTER_VERTICAL
        }
        page.addView(header, matchWrap())
        addText(page, "Unggah foto KTP", 19f, true)
        addText(page, "Pilih foto KTP yang jelas dan tidak buram. Sistem akan membaca data identitas secara otomatis.", 14f)

        preview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.rgb(229, 236, 243))
            contentDescription = "Pratinjau foto KTP"
        }
        val previewParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 190)
        previewParams.topMargin = 12
        page.addView(preview, previewParams)

        val choose = makeButton("Pilih Foto dari Galeri") { imagePicker.launch("image/*") }
        page.addView(choose, matchWrap())
        val read = makeButton("Baca Data KTP") { readKtp() }
        page.addView(read, matchWrap())
        status = TextView(this).apply {
            text = "Belum ada foto KTP yang dipilih."
            textSize = 13f
            setTextColor(Color.DKGRAY)
            setPadding(2, 12, 2, 12)
        }
        page.addView(status)

        addText(page, "Periksa Data Identitas", 19f, true)
        addText(page, "Pastikan data yang terbaca sudah benar. Semua kolom dapat dikoreksi secara manual.", 14f)
        nikInput = addField(page, "NIK", "Masukkan 16 digit NIK")
        namaInput = addField(page, "Nama Lengkap", "Sesuai KTP")
        tempatInput = addField(page, "Tempat Lahir", "Contoh: MANOKWARI")
        tanggalInput = addField(page, "Tanggal Lahir", "DD-MM-YYYY")
        val save = makeButton("Simpan / Konfirmasi Data") {
            val nik = nikInput.text.toString().trim()
            if (nik.length != 16 || !nik.all { it.isDigit() }) {
                nikInput.error = "NIK harus terdiri dari 16 angka"
            } else if (namaInput.text.isNullOrBlank()) {
                namaInput.error = "Nama lengkap wajib diisi"
            } else {
                Toast.makeText(this, "Data berhasil diperiksa. Prototype tidak mengirim data ke server.", Toast.LENGTH_LONG).show()
            }
        }
        page.addView(save, matchWrap())
        addText(page, "Catatan: Prototype demonstrasi. Periksa kembali hasil OCR karena kualitas foto dan tata letak KTP dapat memengaruhi pembacaan.", 12f)
    }


    private fun readKtp() {
        val uri = selectedImage

        if (uri == null) {
            Toast.makeText(
                this,
                "Pilih foto KTP terlebih dahulu",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        status.text = "Sedang membaca teks pada KTP..."

        try {
            val image = InputImage.fromFilePath(this, uri)
            val recognizer = TextRecognition.getClient(
                TextRecognizerOptions.DEFAULT_OPTIONS
            )

            recognizer.process(image)
                .addOnSuccessListener { result ->

                    val lines = result.textBlocks
                        .flatMap { block -> block.lines }
                        .map { it.text.trim() }

                    val fullText = lines.joinToString("\n")

                    // Bersihkan hasil pemindaian sebelumnya
                    nikInput.text.clear()
                    namaInput.text.clear()
                    tempatInput.text.clear()
                    tanggalInput.text.clear()

                    nikInput.error = null
                    namaInput.error = null
                    tempatInput.error = null
                    tanggalInput.error = null

                    if (fullText.isBlank()) {
                        status.text = "Data KTP tidak berhasil terbaca."

                        Toast.makeText(
                            this,
                            "Foto KTP tidak berhasil dibaca. Gunakan foto yang lebih jelas.",
                            Toast.LENGTH_LONG
                        ).show()

                        return@addOnSuccessListener
                    }

                    val missingFields = mutableListOf<String>()

                    // Membaca NIK
                    val nik = Regex("(?<!\\d)\\d{16}(?!\\d)")
                        .find(fullText)?.value

                    if (nik != null) {
                        nikInput.setText(nik)
                    } else {
                        missingFields.add("NIK")
                    }

                    // Membaca nama lengkap
                    val nama = findValueAfterLabel(
                        lines,
                        listOf("NAMA LENGKAP", "NAMA")
                    )

                    if (nama != null) {
                        namaInput.setText(nama)
                    } else {
                        missingFields.add("Nama lengkap")
                    }

                    // Membaca tempat dan tanggal lahir
                    val birth = findBirth(lines)

                    if (birth != null) {
                        if (birth.first.isNotBlank()) {
                            tempatInput.setText(birth.first)
                        } else {
                            missingFields.add("Tempat lahir")
                        }

                        if (birth.second.isNotBlank()) {
                            tanggalInput.setText(birth.second)
                        } else {
                            missingFields.add("Tanggal lahir")
                        }

                    } else {
                        missingFields.add("Tempat lahir")
                        missingFields.add("Tanggal lahir")
                    }

                    // Notifikasi hasil pemindaian
                    if (missingFields.isNotEmpty()) {

                        val pesan = "Data tidak berhasil terbaca: " +
                                missingFields.joinToString(", ")

                        status.text =
                            "$pesan. Silakan isi secara manual."

                        Toast.makeText(
                            this,
                            pesan,
                            Toast.LENGTH_LONG
                        ).show()

                    } else {

                        status.text =
                            "Pemindaian selesai. Periksa kembali semua data sebelum konfirmasi."

                        Toast.makeText(
                            this,
                            "Pemindaian berhasil! Silakan periksa data identitas.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
                .addOnFailureListener { e ->

                    status.text = "Gagal membaca foto KTP."

                    Toast.makeText(
                        this,
                        "Gagal membaca KTP. Silakan coba kembali.",
                        Toast.LENGTH_LONG
                    ).show()
                }
                .addOnCompleteListener {
                    recognizer.close()
                }

        } catch (e: Exception) {

            status.text = "Foto tidak dapat diproses."

            Toast.makeText(
                this,
                "Foto tidak dapat diproses. Silakan pilih foto lain.",
                Toast.LENGTH_LONG
            ).show()
        }
    }





    private fun findValueAfterLabel(
        lines: List<String>,
        labels: List<String>
    ): String? {

        val otherLabels = listOf(
            "NIK",
            "TEMPAT/TGL LAHIR",
            "TEMPATTGLLAHIR",
            "TEMPAT LAHIR",
            "TGL LAHIR",
            "JENIS KELAMIN",
            "GOL DARAH",
            "ALAMAT",
            "RT/RW",
            "KEL/DESA",
            "KECAMATAN",
            "AGAMA",
            "STATUS PERKAWINAN",
            "PEKERJAAN",
            "KEWARGANEGARAAN",
            "BERLAKU HINGGA"
        )

        fun normalize(text: String): String {
            return text.uppercase().filter { it.isLetterOrDigit() }
        }

        fun isValidName(text: String): Boolean {
            val value = text.trim().replace(Regex("\\s+"), " ")

            if (value.isBlank()) return false
            if (value.any { it.isDigit() }) return false

            val normalized = normalize(value)

            if (otherLabels.any {
                    normalized.startsWith(normalize(it))
                }) return false

            // Nama harus memiliki minimal dua kata
            val words = value.split(" ")

            if (words.size < 2) return false

            // Hanya menerima huruf, spasi, tanda titik,
            // tanda petik, dan tanda hubung
            if (!value.matches(Regex("[\\p{L} .'-]+"))) {
                return false
            }

            return words.all { word -> word.any { it.isLetter() } }
        }

        for (i in lines.indices) {
            val line = lines[i].trim()

            for (label in labels.sortedByDescending { it.length }) {

                val pattern = Regex(
                    "^\\s*${Regex.escape(label)}\\b\\s*[:\\-]?\\s*(.*)$",
                    RegexOption.IGNORE_CASE
                )

                val match = pattern.find(line) ?: continue
                val value = match.groupValues[1].trim()

                if (value.isNotBlank()) {
                    if (isValidName(value)) {
                        return value
                    }
                    continue
                }

                // Periksa baris berikutnya jika label berdiri sendiri
                if (i + 1 < lines.size) {
                    val nextLine = lines[i + 1].trim()

                    if (isValidName(nextLine)) {
                        return nextLine
                    }
                }
            }
        }

        return null
    }




    private fun findBirth(lines: List<String>): Pair<String, String>? {
        val dateRegex = Regex("(\\d{2}[-/]\\d{2}[-/]\\d{4})")
        for (line in lines) {
            if (line.uppercase().contains("LAHIR") || dateRegex.containsMatchIn(line)) {
                val date = dateRegex.find(line)?.value ?: continue
                val place = line.substringBefore(date).replace(Regex("(?i)TEMPAT/TGL LAHIR|TEMPAT LAHIR|TGL LAHIR|LAHIR|[:,-]"), " ").trim()
                return Pair(place, date.replace('/', '-'))
            }
        }
        return null
    }

    private fun addField(
        parent: LinearLayout,
        label: String,
        hint: String
    ): EditText {

        addText(parent, label, 14f, true)

        val field = EditText(this).apply {
            this.hint = hint
            textSize = 15f
            setSingleLine(true)
            setPadding(14, 8, 14, 8)
            setBackgroundColor(Color.WHITE)
        }

        val params = matchWrap().apply {
            topMargin = 4
            bottomMargin = 8
        }

        parent.addView(field, params)

        return field
    }

    private fun addText(parent: LinearLayout, value: String, size: Float, bold: Boolean = false) {
        parent.addView(TextView(this).apply {
            text = value
            textSize = size
            setTextColor(Color.rgb(35, 49, 63))
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(2, 12, 2, 4)
        }, matchWrap())
    }

    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.rgb(23, 105, 170))
        setOnClickListener { action() }
        val p = matchWrap().apply { topMargin = 8; bottomMargin = 5 }
        layoutParams = p
    }

    private fun matchWrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
}
