package com.yuva.attendance

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("yuva_local", MODE_PRIVATE) }
    private var currentMobile = ""
    private var currentRole = ""
    private val navy = Color.rgb(20, 35, 65)
    private val blue = Color.rgb(39, 95, 190)

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); showWelcome() }

    private fun users(): JSONArray = try { JSONArray(prefs.getString("users", "[]")) } catch (_: Exception) { JSONArray() }
    private fun saveUsers(a: JSONArray) { prefs.edit().putString("users", a.toString()).apply() }
    private fun findUser(mobile: String): JSONObject? {
        val a = users()
        for (i in 0 until a.length()) if (a.optJSONObject(i)?.optString("mobile") == mobile) return a.optJSONObject(i)
        return null
    }
    private fun hash(password: String, salt: ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120000, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return android.util.Base64.encodeToString(salt, 2) + ":" + android.util.Base64.encodeToString(bytes, 2)
    }
    private fun verify(password: String, stored: String): Boolean = try {
        val p = stored.split(":"); hash(password, android.util.Base64.decode(p[0], 2)) == stored
    } catch (_: Exception) { false }

    private fun base(title: String, subtitle: String): LinearLayout {
        val outer = LinearLayout(this).apply { orientation = 1; setPadding(24, 28, 24, 24); setBackgroundColor(Color.rgb(246,248,252)) }
        val heading = TextView(this).apply { text = title; textSize = 28f; setTextColor(navy); typeface = Typeface.DEFAULT_BOLD }
        val sub = TextView(this).apply { text = subtitle; textSize = 14f; setTextColor(Color.DKGRAY); setPadding(0,8,0,20) }
        outer.addView(heading); outer.addView(sub)
        val scroll = ScrollView(this); scroll.addView(outer); setContentView(scroll)
        return outer
    }
    private fun field(hint: String, password: Boolean = false): EditText = EditText(this).apply {
        this.hint = hint; textSize = 16f; setSingleLine(true)
        if (password) inputType = 129 else inputType =  if (hint.contains("Mobile")) 3 else 1
        setPadding(14,8,14,8)
    }
    private fun button(label: String, parent: LinearLayout, action: () -> Unit) {
        val b = Button(this).apply { text = label; isAllCaps = false; setTextColor(Color.WHITE); setBackgroundColor(blue); setOnClickListener { action() } }
        val lp = LinearLayout.LayoutParams(-1, -2); lp.topMargin = 8; lp.bottomMargin = 4; parent.addView(b, lp)
    }
    private fun note(parent: LinearLayout, text: String) { parent.addView(TextView(this).apply { this.text=text; textSize=13f; setTextColor(Color.DKGRAY); setPadding(0,10,0,10) }) }

    private fun showWelcome() {
        val p = base("YUVA", "QR Attendance Management")
        note(p, "Modern attendance platform • Admin • Staff • Employee")
        if (findUserByRole("ADMIN") == null) {
            note(p, "First-time setup: create the main Admin account.")
            button("Admin Setup", p) { showCreateAdmin() }
        } else {
            button("Login", p) { showLogin() }
            button("Employee Self Registration", p) { showRegister() }
        }
    }
    private fun findUserByRole(role: String): JSONObject? {
        val a=users(); for(i in 0 until a.length()) if(a.optJSONObject(i)?.optString("role")==role) return a.optJSONObject(i); return null
    }
    private fun showCreateAdmin() {
        val p=base("Admin Setup","Create the owner account. Keep the password private.")
        val name=field("Admin Name"); val mobile=field("Admin Mobile Number").apply { setText("9981919371"); isEnabled=false }; val pass=field("Set Admin Password",true)
        p.addView(name); p.addView(mobile); p.addView(pass)
        button("Create Admin",p) {
            val m=mobile.text.toString().trim(); val pw=pass.text.toString()
            if(name.text.isBlank() || m.length<10 || pw.length<6) { toast("Name, valid mobile and 6+ character password required"); return@button }
            if(findUser(m)!=null) { toast("Mobile number already registered"); return@button }
            val a=users(); a.put(JSONObject().put("name",name.text.toString()).put("mobile",m).put("password",hash(pw)).put("role","ADMIN").put("status","ACTIVE").put("permissions",JSONArray())); saveUsers(a)
            currentMobile=m; currentRole="ADMIN"; showDashboard()
        }
    }
    private fun showLogin() {
        val p=base("Welcome back","Login with your mobile number and password.")
        val mobile=field("Mobile Number"); val pass=field("Password",true); p.addView(mobile); p.addView(pass)
        button("Login",p) {
            val u=findUser(mobile.text.toString().trim())
            if(u==null || !verify(pass.text.toString(),u.optString("password"))) { toast("Incorrect mobile number or password"); return@button }
            if(u.optString("status")!="ACTIVE") { toast("Your account is pending approval or inactive"); return@button }
            currentMobile=u.optString("mobile"); currentRole=u.optString("role"); showDashboard()
        }
        button("Employee Registration",p) { showRegister() }
    }
    private fun showRegister() {
        val p=base("Employee Registration","Your account will activate after Admin or an authorized Staff member approves it.")
        val name=field("Full Name"); val mobile=field("Mobile Number"); val pass=field("Create Password",true)
        p.addView(name); p.addView(mobile); p.addView(pass)
        button("Submit Registration",p) {
            val m=mobile.text.toString().trim(); val pw=pass.text.toString()
            if(name.text.isBlank() || m.length<10 || pw.length<6) { toast("Enter name, valid mobile and password of at least 6 characters"); return@button }
            if(findUser(m)!=null) { toast("This mobile number is already registered"); return@button }
            val a=users(); a.put(JSONObject().put("name",name.text.toString()).put("mobile",m).put("password",hash(pw)).put("role","EMPLOYEE").put("status","PENDING").put("permissions",JSONArray())); saveUsers(a)
            toast("Request submitted. Wait for Admin/Staff approval."); showWelcome()
        }
    }
    private fun showDashboard() {
        val u=findUser(currentMobile) ?: run { showWelcome(); return }
        val p=base("YUVA Dashboard","${u.optString("name")} • ${currentRole}")
        when(currentRole) {
            "ADMIN" -> {
                note(p,"Full control: account management, approvals and attendance.")
                button("Create Staff Account",p) { showCreateStaff() }
                button("Pending Employee Requests",p) { showPending() }
                button("All Accounts",p) { showAccounts() }
            }
            "STAFF" -> {
                note(p,"Staff access is limited to permissions granted by Admin.")
                if(hasPermission(u,"approve")) button("Pending Employee Requests",p) { showPending() }
                else note(p,"Employee approval permission has not been granted.")
                button("Employee List",p) { showAccounts() }
            }
            else -> note(p,"Your account is active. Attendance history and QR attendance modules will appear here as they are connected.")
        }
        button("Logout",p) { currentMobile=""; currentRole=""; showWelcome() }
    }
    private fun hasPermission(u: JSONObject, key: String): Boolean {
        val a=u.optJSONArray("permissions") ?: JSONArray()
        for(i in 0 until a.length()) if(a.optString(i)==key) return true
        return false
    }
    private fun showCreateStaff() {
        val p=base("Create Staff","Only Admin can create Staff accounts.")
        val name=field("Staff Name"); val mobile=field("Mobile Number"); val pass=field("Temporary Password",true)
        val approve=CheckBox(this).apply { text="Allow this Staff member to approve Employee registrations"; isChecked=true }
        p.addView(name); p.addView(mobile); p.addView(pass); p.addView(approve)
        button("Create Staff",p) {
            val m=mobile.text.toString().trim(); val pw=pass.text.toString()
            if(name.text.isBlank() || m.length<10 || pw.length<6) { toast("Enter valid details"); return@button }
            if(findUser(m)!=null) { toast("Mobile number already registered"); return@button }
            val perms=JSONArray(); if(approve.isChecked) perms.put("approve")
            val a=users(); a.put(JSONObject().put("name",name.text.toString()).put("mobile",m).put("password",hash(pw)).put("role","STAFF").put("status","ACTIVE").put("permissions",perms)); saveUsers(a)
            toast("Staff account created"); showDashboard()
        }
    }
    private fun showPending() {
        val p=base("Pending Requests","Admin and Staff with approval permission can review these requests.")
        val a=users(); var count=0
        for(i in 0 until a.length()) {
            val u=a.optJSONObject(i) ?: continue
            if(u.optString("role")=="EMPLOYEE" && u.optString("status")=="PENDING") {
                count++; note(p,"${u.optString("name")} • ${u.optString("mobile")}")
                button("Approve ${u.optString("name")}",p) { updateStatus(u.optString("mobile"),"ACTIVE"); showPending() }
                button("Reject ${u.optString("name")}",p) { updateStatus(u.optString("mobile"),"REJECTED"); showPending() }
            }
        }
        if(count==0) note(p,"No pending requests.")
        button("Back",p) { showDashboard() }
    }
    private fun updateStatus(m:String,s:String) {
        val a=users(); for(i in 0 until a.length()) { val u=a.optJSONObject(i) ?: continue; if(u.optString("mobile")==m) u.put("status",s) }; saveUsers(a); toast("Request $s")
    }
    private fun showAccounts() {
        val p=base("Accounts","Local prototype account directory.")
        val a=users()
        for(i in 0 until a.length()) {
            val u=a.optJSONObject(i) ?: continue
            if(currentRole=="STAFF" && u.optString("role")!="EMPLOYEE") continue
            note(p,"${u.optString("name")} | ${u.optString("mobile")} | ${u.optString("role")} | ${u.optString("status")}")
        }
        button("Back",p) { showDashboard() }
    }
    private fun toast(s:String) = Toast.makeText(this,s,Toast.LENGTH_LONG).show()
}
