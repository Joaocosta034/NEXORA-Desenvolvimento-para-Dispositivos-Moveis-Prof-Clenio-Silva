package com.nexora.mobile;

import android.text.InputType;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.LinkedHashMap;
import java.util.Map;

final class SelecaoCategorias {
    private final Map<Long, EditText> selecionadas = new LinkedHashMap<>();

    void mostrar(MainActivity a, LinearLayout lista, JSONArray catalogo, JSONArray atuais) {
        lista.removeAllViews();
        selecionadas.clear();
        Map<Long, String> anteriores = new LinkedHashMap<>();
        if (atuais != null) for (int i = 0; i < atuais.length(); i++) {
            JSONObject item = atuais.optJSONObject(i);
            if (item != null) anteriores.put(item.optLong("tipoServicoId"), item.optString("descricao", ""));
        }
        for (int i = 0; i < catalogo.length(); i++) {
            JSONObject categoria = catalogo.optJSONObject(i);
            if (categoria == null || !categoria.optBoolean("ativo")) continue;
            long id = categoria.optLong("id");
            String nome = categoria.optString("nome");
            if (id <= 0 || nome.isEmpty()) continue;
            CheckBox opcao = new CheckBox(a);
            opcao.setText(nome);
            opcao.setTextSize(15 * a.ui.fontScale());
            opcao.setTextColor(a.ui.textColor(Ui.NAVY));
            opcao.setMinHeight(a.ui.dp(48));
            lista.addView(opcao);
            LinearLayout detalhes = a.ui.column();
            lista.addView(detalhes);
            EditText descricao = categoria.optBoolean("exigeDescricao")
                ? a.ui.field(detalhes, "Descreva o serviço", InputType.TYPE_CLASS_TEXT) : null;
            detalhes.setVisibility(View.GONE);
            opcao.setOnCheckedChangeListener((view, marcado) -> {
                detalhes.setVisibility(marcado && descricao != null ? View.VISIBLE : View.GONE);
                if (marcado) selecionadas.put(id, descricao);
                else selecionadas.remove(id);
            });
            if (anteriores.containsKey(id)) {
                if (descricao != null) descricao.setText(anteriores.get(id));
                opcao.setChecked(true);
            }
        }
        if (lista.getChildCount() == 0) a.ui.addText(lista, "Nenhuma categoria ativa está disponível.", 14, false);
    }

    JSONArray paraApi() throws JSONException {
        if (selecionadas.isEmpty()) throw new IllegalArgumentException("Selecione pelo menos uma categoria de serviço.");
        JSONArray resultado = new JSONArray();
        for (Map.Entry<Long, EditText> categoria : selecionadas.entrySet()) {
            JSONObject item = new JSONObject().put("tipoServicoId", categoria.getKey());
            if (categoria.getValue() != null) {
                String descricao = categoria.getValue().getText().toString().trim();
                if (descricao.isEmpty() || descricao.length() > 300) {
                    throw new IllegalArgumentException("Descreva a categoria Outros em até 300 caracteres.");
                }
                item.put("descricao", descricao);
            }
            resultado.put(item);
        }
        return resultado;
    }
}
