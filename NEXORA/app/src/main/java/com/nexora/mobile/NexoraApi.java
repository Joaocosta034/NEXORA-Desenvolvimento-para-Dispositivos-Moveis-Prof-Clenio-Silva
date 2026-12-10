package com.nexora.mobile;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;



class NexoraApi {
    static final String BASE = "https://nexora-production-19d7.up.railway.app";
    static final String USB = "http://127.0.0.1:18084";

    private final String base;
    private static final String AUTH = "/api/v1/auth";

    NexoraApi() { this(false); }

    NexoraApi(boolean cadastroLocal) {
        base = cadastroLocal ? "http://10.0.2.2:18084" : BASE;
    }

    NexoraApi(int portaLocal) {
        base = "http://10.0.2.2:" + portaLocal;
    }

    NexoraApi(String origem) {
        if (!origem.startsWith("https://") && !USB.equals(origem))
            throw new IllegalArgumentException("A API deve usar HTTPS ou o endereço local via USB");
        base = origem;
    }

    JSONArray dominiosCadastro() throws Exception {
        return new JSONArray(request("/api/v1/auth/dominios-permitidos", null, null));
    }

    JSONArray categoriasCadastro() throws Exception {
        return new JSONArray(request("/api/v1/tipos-servico", null, null));
    }

    JSONObject solicitarCadastro(JSONObject dados) throws Exception {
        return new JSONObject(request(AUTH + "/cadastro", dados, null));
    }

    JSONObject cadastroAcao(String acao, JSONObject dados) throws Exception {
        return new JSONObject(request(AUTH + "/" + acao, dados, null));
    }

    JSONObject criarOcorrencia(JSONObject dados, String sessao) throws Exception {
        return new JSONObject(request("/api/v1/ocorrencias", dados, sessao));
    }

    void enviarEvidencias(long id, java.util.List<EvidenciasOcorrencia.Foto> fotos, String sessao) throws IOException {
        String limite = java.util.UUID.randomUUID().toString();
        HttpURLConnection conexao = abrir("/api/v1/ocorrencias/" + id + "/evidencias", "POST", sessao);
        try {
            conexao.setDoOutput(true);
            conexao.setChunkedStreamingMode(8192);
            conexao.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + limite);
            try (OutputStream out = conexao.getOutputStream()) {
                int numero = 0;
                for (EvidenciasOcorrencia.Foto foto : fotos) {
                    escrever(out, "--" + limite + "\r\nContent-Disposition: form-data; name=\"arquivos\"; filename=\"foto"
                        + (++numero) + "." + foto.extensao() + "\"\r\nContent-Type: " + foto.tipo + "\r\n\r\n");
                    out.write(foto.bytes);
                    escrever(out, "\r\n");
                }
                escrever(out, "--" + limite + "--\r\n");
            }
            validarStatus(conexao);
        } finally {
            conexao.disconnect();
        }
    }

    byte[] baixarEvidencia(long ocorrencia, long evidencia, String sessao) throws IOException {
        HttpURLConnection conexao = abrir("/api/v1/ocorrencias/" + ocorrencia + "/evidencias/" + evidencia + "/arquivo",
            "GET", sessao);
        try {
            conexao.setRequestProperty("Accept", "image/*");
            validarStatus(conexao);
            try (InputStream in = conexao.getInputStream()) {
                return EvidenciasOcorrencia.lerLimitado(in);
            }
        } finally {
            conexao.disconnect();
        }
    }

    private static void escrever(OutputStream out, String texto) throws IOException {
        out.write(texto.getBytes(StandardCharsets.UTF_8));
    }

    private HttpURLConnection abrir(String path, String metodo, String sessao) throws IOException {
        HttpURLConnection conexao = (HttpURLConnection) new URL(base + path).openConnection();
        conexao.setInstanceFollowRedirects(false);
        conexao.setConnectTimeout(10000);
        conexao.setReadTimeout(10000);
        conexao.setRequestMethod(metodo);
        conexao.setRequestProperty("Accept", "application/json");
        if (sessao != null) conexao.setRequestProperty("Authorization", "Bearer " + sessao);
        return conexao;
    }

    private static int validarStatus(HttpURLConnection conexao) throws IOException {
        int status = conexao.getResponseCode();
        if (status < 200 || status >= 300) throw new HttpError(status);
        return status;
    }

    String login(String email, String senha) throws Exception {
        JSONObject credentials = new JSONObject();
        credentials.put("email", email);
        credentials.put("senha", senha);
        return new JSONObject(request("/api/v1/auth/login", credentials, null)).getString("token");
    }

    JSONArray listar(String path, String token) throws Exception {
        return new JSONArray(request(path, null, token));
    }

    JSONObject perfil(String token) throws Exception {
        return new JSONObject(request("/api/v1/auth/me", null, token));
    }

    JSONObject consultar(String path, String token) throws Exception {
        return new JSONObject(request(path, null, token));
    }

    void alterar(String path, String method, JSONObject body, String token) throws Exception {
        request(path, method, body, token);
    }

    private String request(String path, JSONObject body, String token) throws IOException {
        return request(path, body == null ? "GET" : "POST", body, token);
    }

    private String request(String path, String method, JSONObject body, String token) throws IOException {
        HttpURLConnection connection = abrir(path, method, token);
        try {
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                boolean erroCadastro = (AUTH + "/cadastro").equals(path) && (status == 400 || status == 409 || status == 422);
                boolean loginBloqueado = (AUTH + "/login").equals(path) && status == 403;
                String mensagem = erroCadastro || loginBloqueado ? lerMensagemErro(connection) : "";
                throw new HttpError(status, mensagem);
            }
            if (status == 204) return "";
            try (InputStream input = connection.getInputStream();
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }
                return new String(output.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static String lerMensagemErro(HttpURLConnection conexao) {
        try (InputStream entrada = conexao.getErrorStream(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            if (entrada == null) return "";
            byte[] buffer = new byte[512];
            int lidos;
            while (saida.size() < 4096 && (lidos = entrada.read(buffer, 0, Math.min(buffer.length, 4096 - saida.size()))) != -1)
                saida.write(buffer, 0, lidos);
            return new JSONObject(new String(saida.toByteArray(), StandardCharsets.UTF_8)).optString("mensagem", "");
        } catch (IOException | org.json.JSONException error) {
            return "";
        }
    }

    static final class HttpError extends IOException {
        final int status;
        final String mensagem;

        HttpError(int status) {
            this(status, "");
        }

        HttpError(int status, String mensagem) {
            super("HTTP " + status);
            this.status = status;
            this.mensagem = mensagem;
        }
    }
}

