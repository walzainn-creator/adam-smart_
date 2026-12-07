package com.adamsmart.app

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.net.Uri
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

class MainActivity : Activity() {
    private lateinit var geofencingClient: GeofencingClient
    private val requestCode = 501
    private val siteLatitude = 22.3702072
    private val siteLongitude = 57.5114727
    private val radiusMeters = 500f
    private val geofenceId = "ADAM_SHARED_SITE"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        geofencingClient = LocationServices.getGeofencingClient(this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
        }
        layout.addView(TextView(this).apply {
            text = "آدم الذكي\nمشاوي الدار • أصايل • مواقف المحروقي"
            textSize = 23f
        })
        layout.addView(TextView(this).apply {
            text = "\nسيتم إرسال ترحيب عند دخول نطاق 500 متر من الموقع المشترك. لن يصلك تنبيه عند الخروج."
            textSize = 16f
        })
        layout.addView(Button(this).apply {
            text = "تفعيل تنبيه الاقتراب"
            setOnClickListener { requestNeededPermissions() }
        })
        setContentView(layout)
    }

    private fun requestNeededPermissions() {
        val foreground = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        val missingForeground = foreground.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missingForeground.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missingForeground.toTypedArray(), requestCode)
            return
        }
        if (Build.VERSION.SDK_INT >= 29 && ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), requestCode + 1
            )
            return
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), requestCode + 2)
            return
        }
        registerGeofence()
    }

    private fun registerGeofence() {
        val geofence = Geofence.Builder()
            .setRequestId(geofenceId)
            .setCircularRegion(siteLatitude, siteLongitude, radiusMeters)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
            .setLoiteringDelay(0)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .build()
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()
        val intent = Intent(this, GeofenceReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        val pendingIntent = PendingIntent.getBroadcast(this, 701, intent, flags)

        try {
            geofencingClient.addGeofences(request, pendingIntent)
                .addOnSuccessListener {
                    Toast.makeText(this, "تم تفعيل تنبيه الاقتراب بنجاح.", Toast.LENGTH_LONG).show()
                }
                .addOnFailureListener { error ->
                    Toast.makeText(this, "تعذر التفعيل: ${error.localizedMessage ?: "تحقق من إعدادات الموقع"}", Toast.LENGTH_LONG).show()
                }
        } catch (_: SecurityException) {
            Toast.makeText(this, "يرجى السماح للموقع طوال الوقت من إعدادات التطبيق.", Toast.LENGTH_LONG).show()
            if (Build.VERSION.SDK_INT >= 29) {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode in this.requestCode..(this.requestCode + 2)) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                requestNeededPermissions()
            } else {
                Toast.makeText(this, "يلزم السماح بالموقع طوال الوقت والإشعارات لتشغيل التنبيه.", Toast.LENGTH_LONG).show()
            }
        }
    }
}
