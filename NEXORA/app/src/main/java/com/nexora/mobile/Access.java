package com.nexora.mobile;

import org.json.JSONObject;

enum Access {
    ADMINISTRADOR("Administração", "Administrador", "Contratos", "/api/v1/contratos"),
    GESTOR("Gestão imobiliária", "Gestor", "Contratos", "/api/v1/contratos"),
    PROPRIETARIO("Área do proprietário", "Proprietário", "Ocorrências", "/api/v1/ocorrencias"),
    INQUILINO("Área do inquilino", "Inquilino", "Ocorrências", "/api/v1/ocorrencias"),
    PRESTADOR("Área do prestador", "Prestador", "Tipos de serviço", "/api/v1/tipos-servico"),
    INTERESSADO("Minha conta", "Interessado", null, null),
    OUTRO("Minha conta", "Não reconhecido", null, null);

    final String title;
    final String label;
    final String section;
    final String path;

    Access(String title, String label, String section, String path) {
        this.title = title;
        this.label = label;
        this.section = section;
        this.path = path;
    }

    static Access fromProfile(String value) {
        try {
            return valueOf(value);
        } catch (IllegalArgumentException unknown) {
            return OUTRO;
        }
    }

    String describe(JSONObject item) {
        switch (this) {
            case ADMINISTRADOR:
            case GESTOR:
                return "Contrato " + item.optString("numeroContrato", "—")
                        + "\nStatus: " + item.optString("status", "—")
                        + "\nInício: " + item.optString("dataInicio", "—");
            case PROPRIETARIO:
            case INQUILINO:
                return item.optString("descricao", "Ocorrência")
                        + "\nCategoria: " + item.optString("categoria", "—")
                        + "\nStatus: " + item.optString("status", "—");
            case PRESTADOR:
                return item.optString("nome", "Tipo de serviço");
            default:
                throw new IllegalStateException("Perfil sem consulta configurada");
        }
    }
}
