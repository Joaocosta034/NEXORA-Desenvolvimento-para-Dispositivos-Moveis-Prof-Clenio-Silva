package com.nexora.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

final class EvidenciasOcorrencia {
    static final int GALERIA = 742;
    static final int CAMERA = 743;
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_FOTOS = 5;
    private final MainActivity a;
    private final List<Foto> fotos = new ArrayList<>();
    private final String chaveRegistro = java.util.UUID.randomUUID().toString();
    private LinearLayout previa;
    private TextView mensagem;
    private Button galeria;
    private Button camera;
    private Button salvar;
    private boolean ocupado;
    private long ocorrencia;
    private boolean contextoCarregado;

    EvidenciasOcorrencia(MainActivity a) { this.a = a; }

    void formulario() {
        a.detail("Nova ocorrência", () -> { if (!ocupado) a.dashboard(); });
        Spinner imovel = a.spinner(a.content, "Imóvel vinculado", new String[]{"Carregando…"});
        Spinner categoria = a.spinner(a.content, "Categoria", new String[]{"Carregando…"});
        String[] prioridades = {"BAIXA", "MEDIA", "ALTA", "URGENTE"};
        Spinner prioridade = a.spinner(a.content, "Prioridade", new String[]{"Baixa", "Média", "Alta", "Urgente"});
        prioridade.setSelection(1);
        EditText descricao = a.ui.field(a.content, "Descrição", android.text.InputType.TYPE_CLASS_TEXT);
        descricao.setSingleLine(false);
        descricao.getLayoutParams().height = a.ui.dp(112);
        a.ui.addText(a.content, "Fotos da ocorrência", 16, true);
        galeria = a.ui.addButton(a.content, "Escolher foto", false, this::abrirGaleria);
        camera = a.ui.addButton(a.content, "Tirar foto", false, this::abrirCamera);
        previa = a.ui.column();
        a.content.addView(previa);
        mensagem = a.feedback(a.content);
        salvar = a.ui.addButton(a.content, "Registrar ocorrência", true, () -> {});
        atualizarBotoes();
        a.request(sessao -> {
            JSONArray ativos = new JSONArray();
            JSONArray vinculos = a.api.listar("/api/v1/imoveis/meus", sessao);
            for (int i = 0; i < vinculos.length(); i++) {
                JSONObject item = vinculos.optJSONObject(i);
                if (item != null && "ATIVO".equals(item.optString("statusVinculo"))) ativos.put(item);
            }
            JSONArray tipos = new JSONArray();
            JSONArray catalogo = a.api.categoriasCadastro();
            for (int i = 0; i < catalogo.length(); i++) {
                JSONObject item = catalogo.optJSONObject(i);
                if (item != null && item.optBoolean("ativo")) tipos.put(item);
            }
            return new JSONArray[] {ativos, tipos};
        }, listas -> {
            preencher(imovel, listas[0], "identificacao");
            preencher(categoria, listas[1], "nome");
            contextoCarregado = listas[0].length() > 0 && listas[1].length() > 0;
            mensagem.setText(contextoCarregado ? "" : "É preciso ter um imóvel ativo e uma categoria disponível.");
            atualizarBotoes();
            salvar.setOnClickListener(view -> {
                if (ocupado) return;
                if (ocorrencia > 0) {
                    enviarFotos();
                    return;
                }
                String texto = descricao.getText().toString().trim();
                if (texto.length() < 10 || texto.length() > 2000) {
                    mensagem.setText("Descreva o problema com 10 a 2.000 caracteres.");
                    return;
                }
                try {
                    JSONObject corpo = new JSONObject().put("imovelId", listas[0].getJSONObject(imovel.getSelectedItemPosition()).getLong("id"))
                        .put("tipoServicoId", listas[1].getJSONObject(categoria.getSelectedItemPosition()).getLong("id"))
                        .put("descricao", texto).put("prioridade", prioridades[prioridade.getSelectedItemPosition()])
                        .put("chaveRegistro", chaveRegistro);
                    ocupado = true;
                    atualizarBotoes();
                    mensagem.setText("Registrando ocorrência…");
                    a.request(sessao -> a.api.criarOcorrencia(corpo, sessao).getLong("id"), id -> {
                        ocorrencia = id;
                        if (fotos.isEmpty()) {
                            a.select("ocorrencias");
                            return;
                        }
                        imovel.setEnabled(false);
                        categoria.setEnabled(false);
                        prioridade.setEnabled(false);
                        descricao.setEnabled(false);
                        enviarFotos();
                    }, mensagem, null, this::liberar);
                } catch (JSONException erro) {
                    mensagem.setText("Confira o imóvel e a categoria.");
                }
            });
        }, mensagem, null);
    }

    private void preencher(Spinner campo, JSONArray dados, String rotulo) {
        List<String> nomes = new ArrayList<>();
        for (int i = 0; i < dados.length(); i++) nomes.add(dados.optJSONObject(i).optString(rotulo));
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(a,
            android.R.layout.simple_spinner_item, nomes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        campo.setAdapter(adapter);
    }

    private void abrirGaleria() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        abrir(intent, GALERIA);
    }

    private void abrirCamera() {
        abrir(new Intent(MediaStore.ACTION_IMAGE_CAPTURE), CAMERA);
    }

    private void abrir(Intent intent, int codigo) {
        try {
            a.startActivityForResult(intent, codigo);
        } catch (ActivityNotFoundException erro) {
            mensagem.setText("Nenhum aplicativo está disponível para essa opção.");
        }
    }

    void receber(int codigo, int resultado, Intent dados) {
        if (resultado != Activity.RESULT_OK || dados == null || fotos.size() >= MAX_FOTOS || ocupado) return;
        Uri uri = dados.getData();
        Bitmap captura = codigo == CAMERA && dados.getExtras() != null
            ? (Bitmap) dados.getExtras().get("data") : null;
        if (uri == null && captura == null) return;
        ocupado = true;
        atualizarBotoes();
        mensagem.setText("Preparando foto…");
        a.request(sessao -> {
            byte[] bytes;
            if (captura != null) {
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                captura.compress(Bitmap.CompressFormat.JPEG, 90, buffer);
                bytes = buffer.toByteArray();
            } else {
                try (InputStream in = a.getContentResolver().openInputStream(uri)) {
                    bytes = lerLimitado(in);
                }
            }
            BitmapFactory.Options info = new BitmapFactory.Options();
            info.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, info);
            if (!"image/jpeg".equals(info.outMimeType) && !"image/png".equals(info.outMimeType)
                    && !"image/webp".equals(info.outMimeType)) {
                throw new IllegalStateException("Selecione uma imagem JPG, PNG ou WEBP.");
            }
            Bitmap imagem = decodificar(bytes, 480);
            if (imagem == null) throw new IllegalStateException("Não foi possível abrir a imagem.");
            return new Foto(bytes, info.outMimeType, imagem);
        }, foto -> {
            fotos.add(foto);
            atualizarPrevia();
            mensagem.setText("");
            liberar();
        }, mensagem, null, this::liberar);
    }

    private void atualizarPrevia() {
        previa.removeAllViews();
        for (int i = 0; i < fotos.size(); i++) {
            Foto foto = fotos.get(i);
            ImageView imagem = imagem(a, foto.previa);
            imagem.setContentDescription("Prévia da foto " + (i + 1));
            previa.addView(imagem, new LinearLayout.LayoutParams(-1, a.ui.dp(136)));
            a.ui.addButton(previa, "Remover foto " + (i + 1), false, () -> {
                if (ocupado) return;
                fotos.remove(foto);
                atualizarPrevia();
                atualizarBotoes();
            });
        }
    }

    private void enviarFotos() {
        if (fotos.isEmpty()) {
            a.select("ocorrencias");
            return;
        }
        ocupado = true;
        atualizarBotoes();
        mensagem.setText("Enviando " + fotos.size() + (fotos.size() == 1 ? " foto…" : " fotos…"));
        List<Foto> envio = new ArrayList<>(fotos);
        a.request(sessao -> { a.api.enviarEvidencias(ocorrencia, envio, sessao); return true; },
            feito -> a.select("ocorrencias"), mensagem, null, () -> {
                mensagem.setText("A ocorrência já foi registrada. Confira as fotos e tente enviar novamente.");
                salvar.setText("Tentar enviar fotos novamente");
                liberar();
            });
    }

    private void liberar() {
        ocupado = false;
        atualizarBotoes();
    }

    private void atualizarBotoes() {
        boolean podeAnexar = !ocupado && fotos.size() < MAX_FOTOS;
        galeria.setEnabled(podeAnexar);
        camera.setEnabled(podeAnexar);
        salvar.setEnabled(!ocupado && contextoCarregado);
    }

    static void mostrar(MainActivity a, long id, Runnable voltar) {
        a.detail("Fotos da ocorrência", voltar);
        TextView mensagem = a.feedback(a.content);
        a.request(sessao -> a.api.listar("/api/v1/ocorrencias/" + id + "/evidencias", sessao), itens -> {
            mensagem.setVisibility(View.GONE);
            if (itens.length() == 0) a.ui.addText(a.content, "Nenhuma foto anexada.", 14, false);
            for (int i = 0; i < itens.length(); i++) {
                JSONObject item = itens.optJSONObject(i);
                if (item == null || item.optLong("id") <= 0) continue;
                long evidencia = item.optLong("id");
                String titulo = "Foto " + (i + 1);
                TextView retorno = a.feedback(a.content);
                retorno.setText("");
                a.ui.addButton(a.content, "Abrir " + titulo.toLowerCase(java.util.Locale.ROOT), false, () -> {
                    retorno.setText("Carregando foto…");
                    a.request(sessao -> {
                        Bitmap bitmap = decodificar(a.api.baixarEvidencia(id, evidencia, sessao), 1400);
                        if (bitmap == null) throw new IllegalStateException("Não foi possível abrir a foto.");
                        return bitmap;
                    }, bitmap -> {
                        retorno.setText("");
                        ImageView ampliada = imagem(a, bitmap);
                        ampliada.setContentDescription(titulo + " ampliada");
                        new AlertDialog.Builder(a).setTitle(titulo).setView(ampliada)
                            .setPositiveButton("Fechar", null).show();
                    }, retorno, null);
                });
            }
        }, mensagem, null);
    }

    private static ImageView imagem(MainActivity a, Bitmap bitmap) {
        ImageView view = new ImageView(a);
        view.setAdjustViewBounds(true);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setImageBitmap(bitmap);
        return view;
    }

    static byte[] lerLimitado(InputStream entrada) throws IOException {
        if (entrada == null) throw new IllegalStateException("Não foi possível ler a imagem.");
        ByteArrayOutputStream dados = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = entrada.read(buffer)) != -1;) {
            if (dados.size() + n > MAX_BYTES) throw new IllegalStateException("A imagem deve ter até 5 MB.");
            dados.write(buffer, 0, n);
        }
        return dados.toByteArray();
    }

    private static Bitmap decodificar(byte[] bytes, int tamanho) {
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opcoes);
        opcoes.inSampleSize = 1;
        while (Math.max(opcoes.outWidth, opcoes.outHeight) / opcoes.inSampleSize > tamanho) opcoes.inSampleSize *= 2;
        opcoes.inJustDecodeBounds = false;
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opcoes);
    }

    static final class Foto {
        final byte[] bytes;
        final String tipo;
        final Bitmap previa;

        Foto(byte[] bytes, String tipo, Bitmap previa) {
            this.bytes = bytes;
            this.tipo = tipo;
            this.previa = previa;
        }

        String extensao() { return "image/jpeg".equals(tipo) ? "jpg" : tipo.substring("image/".length()); }
    }
}
