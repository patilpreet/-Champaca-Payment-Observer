package in.champaca.observer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var endpointInput: EditText
    private lateinit var secretInput: EditText
    private lateinit var enabledSwitch: SwitchCompat
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        endpointInput = findViewById(R.id.endpointInput)
        secretInput = findViewById(R.id.secretInput)
        enabledSwitch = findViewById(R.id.enabledSwitch)
        statusView = findViewById(R.id.statusView)

        endpointInput.setText(Prefs.endpoint(this))
        secretInput.setText(Prefs.secret(this))
        enabledSwitch.isChecked = Prefs.enabled(this)

        findViewById<Button>(R.id.saveButton).setOnClickListener { saveSettings() }
        findViewById<Button>(R.id.refreshButton).setOnClickListener { refreshLog() }
        findViewById<Button>(R.id.grantButton).setOnClickListener { requestSmsPermission() }

        refreshLog()
        requestSmsPermission()
    }

    override fun onResume() {
        super.onResume()
        refreshLog()
    }

    private fun saveSettings() {
        val endpoint = endpointInput.text.toString().trim()
        val secret = secretInput.text.toString().trim()
        val enabled = enabledSwitch.isChecked

        if (enabled && !endpoint.startsWith("http://") && !endpoint.startsWith("https://")) {
            toast(getString(R.string.invalid_url))
            return
        }
        if (enabled && secret.isEmpty()) {
            toast(getString(R.string.missing_secret))
            return
        }

        Prefs.save(this, endpoint, secret, enabled)
        toast(getString(R.string.saved))
        refreshLog()
    }

    private fun refreshLog() {
        val log = Prefs.log(this)
        val permission = if (hasSmsPermission()) "granted" else "missing"
        val header = "enabled=${Prefs.enabled(this)}  sms=$permission"
        statusView.text = if (log.isBlank()) header else "$header\n\n$log"
    }

    private fun requestSmsPermission() {
        if (hasSmsPermission()) {
            toast(getString(R.string.permission_ok))
            return
        }
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS),
            REQUEST_SMS
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_SMS) {
            val granted = grantResults.isNotEmpty() &&
                grantResults.all { it == PackageManager.PERMISSION_GRANTED }
            toast(getString(if (granted) R.string.permission_ok else R.string.permission_denied))
            refreshLog()
        }
    }

    private fun hasSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val REQUEST_SMS = 1001
    }
}
