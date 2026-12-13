package com.sumup.donationbox;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.sumup.merchant.reader.models.TransactionInfo;
import com.sumup.merchant.reader.api.SumUpAPI;
import com.sumup.merchant.reader.api.SumUpLogin;

public class MainActivity extends Activity {

    private static final int REQUEST_CODE_LOGIN = 1;
    private static final int REQUEST_CODE_PAYMENT = 2;
    private static final int REQUEST_CODE_CARD_READER_PAGE = 4;

    private TextView mResultCode;
    private TextView mResultMessage;
    private TextView mTxCode;
    private TextView mReceiptSent;
    private TextView mTxInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        findViews();

        Button login = (Button) findViewById(R.id.button_login);
        login.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Please go to https://me.sumup.com/developers to get your Affiliate Key by entering the application ID of your app. (com.church.donationbox, see applicationId in app/build.gradle)
                SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
                String affiliateKey = prefs.getString(SettingsActivity.KEY_AFFILIATE_ID, "").trim();

                if(!affiliateKey.isEmpty()) {
                    SumUpLogin sumupLogin = SumUpLogin.builder(affiliateKey).build(); // Production
                    SumUpAPI.openLoginActivity(MainActivity.this, sumupLogin, REQUEST_CODE_LOGIN);
                } else {
                    Toast.makeText(MainActivity.this, getString(R.string.affiliate_id_not_set), Toast.LENGTH_SHORT).show();
                }
            }
        });

        Button logMerchant = (Button) findViewById(R.id.button_log_merchant);
        logMerchant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!SumUpAPI.isLoggedIn()) {
                    mResultCode.setText(String.format("%s %s",getString(R.string.result_code), SumUpAPI.Response.ResultCode.ERROR_NOT_LOGGED_IN));
                    mResultMessage.setText(String.format("%s %s",getString(R.string.message), getString(R.string.not_logged_in)));
                    Toast.makeText(MainActivity.this, getString(R.string.not_logged_in), Toast.LENGTH_SHORT).show();
                } else if (SumUpAPI.getCurrentMerchant() == null || SumUpAPI.getCurrentMerchant().getCurrency() == null) {
                    mResultMessage.setText(String.format("%s %s",getString(R.string.message), getString(R.string.not_available)));
                } else {
                    mResultCode.setText(String.format("%s %s",getString(R.string.result_code), SumUpAPI.Response.ResultCode.SUCCESSFUL));
                    mResultMessage.setText(
                            String.format("%s %s, %s %s",
                                    getString(R.string.currency),
                                    SumUpAPI.getCurrentMerchant().getCurrency().getIsoCode(),
                                    getString(R.string.merchant_code),
                                    SumUpAPI.getCurrentMerchant().getMerchantCode()));
                }
            }
        });

        Button openKioskModeButton = (Button) findViewById(R.id.button_open_kiosk_mode);
        openKioskModeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!SumUpAPI.isLoggedIn()) {
                    mResultCode.setText(String.format("%s %s",getString(R.string.result_code),SumUpAPI.Response.ResultCode.ERROR_NOT_LOGGED_IN));
                    mResultMessage.setText(String.format("%s %s",getString(R.string.message),getString(R.string.not_logged_in)));
                    Toast.makeText(MainActivity.this, getString(R.string.not_logged_in), Toast.LENGTH_SHORT).show();
                } else {
                    Intent intent = new Intent(MainActivity.this, KioskActivity.class);
                    startActivity(intent);
                }
            }
        });

        // Add a new button for settings
        Button settingsButton = (Button) findViewById(R.id.button_settings);
        settingsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
                startActivity(intent);
            }
        });

        Button cardReaderPage = (Button) findViewById(R.id.button_card_reader_page);
        cardReaderPage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SumUpAPI.openCardReaderPage(MainActivity.this, REQUEST_CODE_CARD_READER_PAGE);
            }
        });

//        Button prepareCardTerminal = (Button) findViewById(R.id.button_prepare_card_terminal);
//        prepareCardTerminal.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View v) {
//                SumUpAPI.prepareForCheckout();
//            }
//        });

        Button btnLogout = (Button) findViewById(R.id.button_logout);
        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SumUpAPI.logout();
                Toast.makeText(MainActivity.this, getString(R.string.logged_out_success), Toast.LENGTH_SHORT).show();
            }

        });

        // Initialize SharedPreferences with default values if not already set
        initializeDefaultSettings();
    }

    private void initializeDefaultSettings() {
        SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        // Set default values if not already set
        if (!prefs.contains(SettingsActivity.KEY_AMOUNT_1)) {
            editor.putString(SettingsActivity.KEY_AMOUNT_1, SettingsActivity.DEFAULT_AMOUNT_1);
        }

        if (!prefs.contains(SettingsActivity.KEY_AMOUNT_2)) {
            editor.putString(SettingsActivity.KEY_AMOUNT_2, SettingsActivity.DEFAULT_AMOUNT_2);
        }

        if (!prefs.contains(SettingsActivity.KEY_AMOUNT_3)) {
            editor.putString(SettingsActivity.KEY_AMOUNT_3, SettingsActivity.DEFAULT_AMOUNT_3);
        }

        editor.apply();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        resetViews();

        switch (requestCode) {
            case REQUEST_CODE_LOGIN:
            case REQUEST_CODE_CARD_READER_PAGE:
                setResultCodeAndMessage(data);
                break;

            case REQUEST_CODE_PAYMENT:
                if (data != null && data.getExtras() != null) {
                    Bundle extra = data.getExtras();

                    mResultCode.setText(String.format("%s %s",getString(R.string.result_code), extra.getInt(SumUpAPI.Response.RESULT_CODE)));
                    mResultMessage.setText(String.format("%s %s",getString(R.string.message),extra.getString(SumUpAPI.Response.MESSAGE)));

                    String txCode = extra.getString(SumUpAPI.Response.TX_CODE);
                    mTxCode.setText(txCode == null ? "" : getString(R.string.transaction_code) + " " + txCode);

                    boolean receiptSent = extra.getBoolean(SumUpAPI.Response.RECEIPT_SENT);
                    mReceiptSent.setText(String.format("%s %s",getString(R.string.receipt_sent), receiptSent));

                    TransactionInfo transactionInfo = extra.getParcelable(SumUpAPI.Response.TX_INFO);
                    mTxInfo.setText(transactionInfo == null ? "" : String.format("%s %s",getString(R.string.transaction_info), transactionInfo));
                }
                break;

            default:
                break;
        }
    }

    private void setResultCodeAndMessage(Intent data) {
        if (data != null && data.getExtras() != null) {
            Bundle extra = data.getExtras();
            mResultCode.setText(String.format("%s %s",getString(R.string.result_code), extra.getInt(SumUpAPI.Response.RESULT_CODE)));
            mResultMessage.setText(String.format("%s %s",getString(R.string.message), extra.getString(SumUpAPI.Response.MESSAGE)));
        }
    }

    private void resetViews() {
        mResultCode.setText("");
        mResultMessage.setText("");
        mTxCode.setText("");
        mReceiptSent.setText("");
        mTxInfo.setText("");
    }

    private void findViews() {
        mResultCode = (TextView) findViewById(R.id.result);
        mResultMessage = (TextView) findViewById(R.id.result_msg);
        mTxCode = (TextView) findViewById(R.id.tx_code);
        mReceiptSent = (TextView) findViewById(R.id.receipt_sent);
        mTxInfo = (TextView) findViewById(R.id.tx_info);
    }
}