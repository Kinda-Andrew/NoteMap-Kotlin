package com.example.setupformaps

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.setupformaps.application.DatabaseManager
import com.example.setupformaps.application.NavigationManager
import com.example.setupformaps.application.Permissions
import com.example.setupformaps.user.Caretaker
import com.example.setupformaps.user.Commuter

/**
 * Main Activity that opens on launch of the app.
 * Used for role selection and pairing.
 * */
class RoleSelectionActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        CONTEXT = applicationContext;
        APPLICATION = application;
        val homePageActivity = Intent(this, HomePageActivity::class.java);

        setContentView(R.layout.activity_role_selection)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.role_selection)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        Permissions.request(Manifest.permission.POST_NOTIFICATIONS, 0, this)

        val radioGroup = findViewById<RadioGroup>(R.id.roleRadioGroup)

        val pairingCodeDisplay = findViewById<TextView>(R.id.pairingCodeLabel)
        val generateCodeButton = findViewById<Button>(R.id.generateCodeButton)

        val pairingCodeInput = findViewById<EditText>(R.id.pairingCodeInput)

        val continueButton = findViewById<Button>(R.id.continueButton)


        pairingCodeDisplay.text = DatabaseManager.generateCode();

        radioGroup.setOnCheckedChangeListener {group, checkedId ->
            if (checkedId == R.id.caretakerRadio) {
                pairingCodeDisplay.visibility = View.GONE;
                generateCodeButton.visibility = View.GONE;

                pairingCodeInput.visibility = View.VISIBLE;
            }
            else{
                pairingCodeDisplay.visibility = View.VISIBLE;
                generateCodeButton.visibility = View.VISIBLE;

                pairingCodeInput.visibility = View.GONE;
            }
        }

        continueButton.setOnClickListener {
            continueButton.isEnabled = false;
            if (radioGroup.checkedRadioButtonId == R.id.caretakerRadio){
                val code = pairingCodeInput.text.toString();
                DatabaseManager.ifKeyExists(code,
                    {
                        user = Caretaker(code);
                        startActivity(homePageActivity);
                        continueButton.isEnabled = true;
                    },
                    {// pairing code doesn't exist in database
                        continueButton.isEnabled = true;
                    }
                );
            }
            else{
                user = Commuter(pairingCodeDisplay.text.toString());

                NavigationManager.requestTermsAcceptance(
                    this,
                    {
                        termsAccepted ->
                        NavigationManager.initializeNavigationSdk (
                            {
                                startActivity(homePageActivity);
                                continueButton.isEnabled = true;
                            },
                            {
                                continueButton.isEnabled = true;
                            }
                        )
                    }
                )
            }
        }
    }
}





