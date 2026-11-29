package br.conexao.terraria;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.net.Inet4Address;

public final class MainActivity extends Activity {
    private static final int TERRARIA_PORT = 7777;
    private TextView address;
    private Button share;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(24 * getResources().getDisplayMetrics().density);
        page.setPadding(padding, padding * 2, padding, padding);

        TextView title = new TextView(this);
        title.setText("Conexão Terraria");
        title.setTextSize(28);
        title.setTypeface(null, Typeface.BOLD);
        page.addView(title);

        TextView instructions = new TextView(this);
        instructions.setText("Teste no mesmo Wi-Fi. Compartilhe o endereço e volte ao mundo hospedado no Terraria.");
        instructions.setTextSize(17);
        page.addView(instructions);

        address = new TextView(this);
        address.setTextSize(22);
        address.setTextIsSelectable(true);
        page.addView(address);

        Button refresh = new Button(this);
        refresh.setText("Atualizar endereço");
        refresh.setOnClickListener(view -> refreshAddress());
        page.addView(refresh);

        share = new Button(this);
        share.setText("Compartilhar endereço");
        share.setOnClickListener(view -> shareAddress());
        page.addView(share);
        android.widget.EditText relay = new android.widget.EditText(this);
        relay.setHint("Domínio do intermediário");
        relay.setSingleLine(true);
        page.addView(relay);

        android.widget.EditText token = new android.widget.EditText(this);
        token.setHint("Chave privada do túnel");
        token.setInputType(129);
        token.setSingleLine(true);
        page.addView(token);

        Button start = new Button(this);
        start.setText("Iniciar túnel");
        start.setOnClickListener(view -> {
            String domain = relay.getText().toString().trim();
            String key = token.getText().toString().trim();
            if (!domain.matches("[A-Za-z0-9.-]+") || !key.matches("[a-f0-9]{64}")) {
                relay.setError("Preencha o domínio e a chave de 64 caracteres.");
                return;
            }
            Intent intent = new Intent(this, TunnelService.class);
            intent.putExtra("host", domain);
            intent.putExtra("token", key);
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
            else startService(intent);
            address.setText("Endereço para testar: " + domain + ":" + TERRARIA_PORT);
        });
        page.addView(start);

        Button stop = new Button(this);
        stop.setText("Parar túnel");
        stop.setOnClickListener(view -> {
            stopService(new Intent(this, TunnelService.class));
            refreshAddress();
        });
        page.addView(stop);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAddress();
    }

    private void refreshAddress() {
        String ip = wifiAddress();
        address.setText(ip == null ? "Conecte o celular ao Wi-Fi." : ip + ":" + TERRARIA_PORT);
        share.setEnabled(ip != null);
    }

    private void shareAddress() {
        String ip = wifiAddress();
        if (ip == null) {
            refreshAddress();
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, "Terraria — IP " + ip + ", porta " + TERRARIA_PORT + " (mesmo Wi-Fi)");
        startActivity(Intent.createChooser(send, "Compartilhar endereço"));
    }

    private String wifiAddress() {
        ConnectivityManager connectivity = getSystemService(ConnectivityManager.class);
        if (connectivity == null) return null;
        for (Network network : connectivity.getAllNetworks()) {
            NetworkCapabilities capabilities = connectivity.getNetworkCapabilities(network);
            if (capabilities == null || !capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
            LinkProperties properties = connectivity.getLinkProperties(network);
            if (properties == null) continue;
            for (LinkAddress link : properties.getLinkAddresses()) {
                if (link.getAddress() instanceof Inet4Address
                        && !link.getAddress().isLoopbackAddress()
                        && !link.getAddress().isLinkLocalAddress()) {
                    return link.getAddress().getHostAddress();
                }
            }
        }
        return null;
    }
}

