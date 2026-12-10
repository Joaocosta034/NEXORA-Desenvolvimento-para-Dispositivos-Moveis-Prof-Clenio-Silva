package com.nexora.mobile;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

/** Telas administrativas. Reutiliza a mesma API e nunca altera registros de auditoria. */
final class AdminArea {
    private final MainActivity a;
    private JSONArray auditRows = new JSONArray();
    private final Map<Long,JSONObject> people = new HashMap<>();
    private String exportAction = "Todas", exportPeriod = "Todo o período";
    private String exportSearch = "";
    AdminArea(MainActivity activity) { a=activity; }
    private Ui ui(){return a.ui;}
    private boolean admin(){return "ADMINISTRADOR".equals(a.role);}
    private boolean management(){return admin()||"GESTOR".equals(a.role);}
    private static String v(JSONObject o,String key){return MainActivity.value(o,key);}
    private void page(String name){a.detail(name,a::dashboard);}
    private void note(String title,String text){ui().info(a.content,title,text,"shield");}
    void home(){
        if(!admin())return;
        ui().space(a.content, 8);
        ui().addText(a.content, "Visão geral", 18, true);
        ui().space(a.content, 10);
        TextView message=a.feedback(a.content);
        a.request(session -> {
            JSONObject result=new JSONObject();
            String[] keys={"usuarios","empresas","imoveis","contratos","ocorrencias","orcamentos"};
            for(String key:keys){
                try{result.put(key,a.api.listar("/api/v1/"+key,session));}
                catch(NexoraApi.HttpError error){if(error.status==401)throw error;result.put(key,JSONObject.NULL);}
            }
            try{result.put("audit",new JSONObject().put("content",allAudit(session)));}
            catch(NexoraApi.HttpError error){if(error.status==401)throw error;}
            return result;
        },data -> {
            message.setVisibility(View.GONE);
            JSONArray users=data.optJSONArray("usuarios"); people.clear();
            if(users!=null)for(int i=0;i<users.length();i++)people.put(users.optJSONObject(i).optLong("id"),users.optJSONObject(i));
            String activeUsers="Não informado";
            if(users!=null){boolean complete=true;int active=0;for(int i=0;i<users.length();i++){
                JSONObject user=users.optJSONObject(i);if(!user.has("ativo")){complete=false;break;}if(user.optBoolean("ativo"))active++;
            }activeUsers=complete?String.valueOf(active):"Não informado";}
            JSONObject audit=data.optJSONObject("audit");
            JSONArray recent=audit==null?null:audit.optJSONArray("content");
            String lastDay="Indisponível";
            if(recent!=null){int total=0;long since=System.currentTimeMillis()-86400000L;for(int i=0;i<recent.length();i++){Date when=parse(recent.optJSONObject(i).optString("dataHora"));if(when!=null&&when.getTime()>=since)total++;}lastDay=String.valueOf(total);}
            metricRow(a.content, "Usuários ativos", activeUsers, "Empresas", size(data.optJSONArray("empresas")),
                    ui().softBlue(), Ui.BLUE);
            metricRow(a.content, "Imóveis", size(data.optJSONArray("imoveis")), "Contratos ativos",
                    stateCount(data.optJSONArray("contratos"), "ATIVO"),
                    ui().softGreen(), ui().greenText());
            metricRow(a.content, "Orçamentos pendentes", stateCount(data.optJSONArray("orcamentos"), "PENDENTE"),
                    "Ações (24h)", lastDay, ui().softOrange(), ui().orangeText());
            ui().addText(a.content,"Usuários cadastrados: "+size(users),13,false);
            ui().space(a.content, 18);
            JSONArray occurrences=data.optJSONArray("ocorrencias");
            ui().addText(a.content,"Ocorrências",19,true);
            if(occurrences==null)note("Consulta indisponível","Não foi possível consultar as ocorrências. Tente novamente.");
            else if (occurrences.length() == 0) {
                ui().info(a.content, "Nenhuma ocorrência cadastrada",
                        "Os gráficos aparecem quando houver ocorrências disponíveis.", "list");
            } else {
                LinkedHashMap<String,Integer> states=new LinkedHashMap<>();
                for(int i=0;i<occurrences.length();i++){String state=a.status(v(occurrences.optJSONObject(i),"status"));states.put(state,states.getOrDefault(state,0)+1);}
                chart(a.content, "Ocorrências por situação", states, Ui.BLUE);
                LinkedHashMap<String,Integer> monthly=new LinkedHashMap<>();long totalTime=0;int completed=0,unknown=0;
                for(int i=0;i<occurrences.length();i++){
                    JSONObject item=occurrences.optJSONObject(i);String opened=item.optString("dataAbertura","");
                    Date begin=occurrenceDate(opened),finish=occurrenceDate(item.optString("dataConclusao",""));
                    if(begin==null){unknown++;continue;}if(opened.length()>=7)add(monthly,opened.substring(0,7));
                    if(finish!=null&&finish.getTime()>=begin.getTime()&&Arrays.asList("CONCLUIDA","ENCERRADA").contains(item.optString("status"))){totalTime+=finish.getTime()-begin.getTime();completed++;}
                }
                TreeMap<String,Integer> sorted=new TreeMap<>(monthly);while(sorted.size()>6)sorted.pollFirstEntry();
                chart(a.content, "Ocorrências por mês (UTC)", sorted, Ui.BLUE);
                ui().addText(a.content,completed==0?"Tempo médio: aguardando conclusões com datas registradas.":String.format(Locale.forLanguageTag("pt-BR"),"Tempo médio de conclusão: %.1f horas (%d ocorrências)",totalTime/3600000.0/completed,completed),14,false);
                if(unknown>0)ui().addText(a.content,unknown+" ocorrências antigas sem data de abertura. Não entram no gráfico mensal.",12,false);
                ui().space(a.content, 12);
                ui().addText(a.content, "Últimas ocorrências", 16, true);
                for(int i=occurrences.length()-1;i>=Math.max(0,occurrences.length()-3);i--){JSONObject item=occurrences.optJSONObject(i);
                    ui().item(a.content,v(item,"descricao"),"OC-"+v(item,"id"),a.status(v(item,"status")),"list",() -> a.occurrenceDetail(item));}
            }
            ui().addButton(a.content,"Ver todas as ocorrências",true,() -> a.select("ocorrencias"));
            ui().addText(a.content,"Atividades recentes",19,true);
            if(recent==null)note("Auditoria indisponível","Tente abrir o histórico novamente.");
            else if(recent.length()==0)ui().addText(a.content,"Nenhum registro encontrado.",14,false);
            else for(int i=0;i<Math.min(3,recent.length());i++){JSONObject item=recent.optJSONObject(i);auditItem(a.content,item);}
            ui().addButton(a.content,"Histórico de auditoria",false,this::audit);
        },message,null);
    }
    private String size(JSONArray list){return list==null?"Indisponível":String.valueOf(list.length());}
    private void metricRow(LinearLayout parent,String first,String firstValue,String second,String secondValue,int background,int accent){
        LinearLayout row=ui().row();String[] labels={first,second},values={firstValue,secondValue};
        for(int i=0;i<2;i++){LinearLayout card=ui().column();card.setPadding(ui().dp(14),ui().dp(12),ui().dp(12),ui().dp(12));
            card.setBackground(ui().background(background,18));
            card.addView(ui().text(values[i],values[i].length()>8?14:28,accent,true));
            ui().space(card,4);card.addView(ui().text(labels[i],12,Ui.NAVY,false));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-1,1);if(i==0)params.rightMargin=ui().dp(10);row.addView(card,params);}
        parent.addView(row,new LinearLayout.LayoutParams(-1,-2));ui().space(parent,10);
    }

    private void chart(LinearLayout parent, String title, Map<String, Integer> values, int color) {
        LinearLayout card = ui().card(parent);
        ui().addText(card, title, 16, true);
        ui().space(card, 10);
        if (values.isEmpty()) {
            ui().addText(card, "Sem registros no período.", 14, false);
            return;
        }
        int max = Collections.max(values.values());
        for (Map.Entry<String, Integer> entry : values.entrySet()) {
            LinearLayout legend = ui().row();
            legend.addView(ui().text(entry.getKey(), 13, Ui.NAVY, false),
                    new LinearLayout.LayoutParams(0, -2, 1));
            legend.addView(ui().text(String.valueOf(entry.getValue()), 13, Ui.NAVY, true));
            card.addView(legend);
            ui().space(card, 4);
            android.widget.FrameLayout track = new android.widget.FrameLayout(a);
            track.setBackground(ui().background(ui().softBlue(), 5));
            track.setClipToOutline(true);
            View fill = new View(a);
            fill.setBackground(ui().background(ui().textColor(color), 5));
            track.addView(fill, new android.widget.FrameLayout.LayoutParams(0, -1));
            track.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
                int width = Math.round((right - left) * (entry.getValue() / (float) max));
                if (fill.getLayoutParams().width != width) {
                    fill.getLayoutParams().width = width;
                    fill.requestLayout();
                }
            });
            card.addView(track, new LinearLayout.LayoutParams(-1, ui().dp(8)));
            ui().space(card, 10);
        }
    }
    private String stateCount(JSONArray list,String state){if(list==null)return "Indisponível";int n=0;for(int i=0;i<list.length();i++)if(state.equals(list.optJSONObject(i).optString("status")))n++;return String.valueOf(n);}

    void apiStatus(){
        page("Status da API");
        note("Uma API para site e app",NexoraApi.BASE+"\nO app e o site consultam o mesmo backend. Esta consulta informa a resposta da aplicação, sem verificar todos os serviços do banco.");
        TextView message=a.feedback(a.content);
        a.request(session -> a.api.consultar("/api/v1/status",null),result -> {
            message.setText("UP".equals(result.optString("status"))?"API disponível":"Resposta recebida: "+result.optString("status"));
            ui().addText(a.content,"Aplicação: "+result.optString("aplicacao","NEXORA"),15,true);
            ui().addButton(a.content,"Consultar novamente",true,this::apiStatus);
        },message,null);
    }

    void companies(){
        if(!management())return;
        page("Empresas"); ui().addButton(a.content,"Cadastrar empresa",true,() -> companyForm(null));
        a.simpleList("/api/v1/empresas",(parent,item) -> ui().item(parent,v(item,"razaoSocial"),"CNPJ: "+v(item,"cnpj"),
            item.optBoolean("ativo")?"Ativa":"Inativa","house",() -> companyDetail(item)));
    }
    private void companyDetail(JSONObject item){
        a.detail("Empresa", this::companies);ui().addText(a.content,v(item,"razaoSocial"),22,true);
        ui().addText(a.content,"CNPJ: "+v(item,"cnpj"),15,false);
        ui().addButton(a.content,"Editar razão social",true,() -> companyForm(item));
        ui().addButton(a.content,"Desativar empresa",false,() -> new AlertDialog.Builder(a).setTitle("Desativar empresa?")
            .setMessage("O cadastro e os registros de auditoria serão preservados.")
            .setNegativeButton("Voltar",null).setPositiveButton("Desativar",(d,w) -> {
                TextView message=a.feedback(a.content);a.mutate(null,message,"/api/v1/empresas/"+v(item,"id"),"DELETE",null,this::companies);
            }).show());
        note("Portfólio da empresa","Endereço e quantidade de imóveis por empresa aguardam a ligação desses dados na API. Não são exibidas estimativas.");
    }
    private void companyForm(JSONObject item){
        a.detail(item==null?"Nova empresa":"Editar empresa", item == null ? this::companies : () -> companyDetail(item));
        EditText name=ui().field(a.content,"Razão social",InputType.TYPE_CLASS_TEXT);
        EditText cnpj=ui().field(a.content,"CNPJ (14 dígitos)",InputType.TYPE_CLASS_NUMBER);
        if(item!=null){name.setText(v(item,"razaoSocial"));cnpj.setText(v(item,"cnpj"));cnpj.setEnabled(false);}
        TextView message=a.feedback(a.content);message.setText("O CNPJ não pode ser alterado nesta tela.");
        Button save=ui().addButton(a.content,"Salvar empresa",true,() -> {});
        save.setOnClickListener(view -> {try{
            String document=a.required(cnpj).replaceAll("\\D","");if(!document.matches("\\d{14}"))throw new IllegalArgumentException();
            JSONObject body=new JSONObject();body.put("razaoSocial",a.required(name));body.put("cnpj",document);
            a.mutate(save,message,"/api/v1/empresas"+(item==null?"":"/"+v(item,"id")),item==null?"POST":"PUT",body,this::companies);
        }catch(Exception error){message.setText("Informe a razão social e um CNPJ com 14 dígitos.");}});
    }

    void users(){
        if (!admin()) return;
        a.detail("Usuários", () -> a.select("inicio"));
        if (a.usaApiDoSite()) {
            ui().addButton(a.content, "Cadastrar gestor e imobiliária", true, () -> a.cadastroAdministrativo(true));
            ui().addButton(a.content, "Cadastrar proprietário", false, () -> a.cadastroAdministrativo(false));
        } else {
            ui().addButton(a.content, "Cadastrar usuário", true, a::userForm);
        }
        Spinner situacao = a.spinner(a.content, "Situação dos usuários", new String[]{"Todos", "Ativos", "Inativos"});
        LinearLayout lista = ui().column();
        a.content.addView(lista);
        TextView mensagem = a.feedback(lista);
        a.request(sessao -> a.api.listar("/api/v1/usuarios", sessao), usuarios -> {
            Runnable renderizar = () -> {
                lista.removeAllViews();
                int filtro = situacao.getSelectedItemPosition();
                JSONArray exibidos = new JSONArray();
                for (int i = 0; i < usuarios.length(); i++) {
                    JSONObject item = usuarios.optJSONObject(i);
                    if (item != null && (filtro == 0 || (!item.isNull("ativo") && item.optBoolean("ativo") == (filtro == 1))))
                        exibidos.put(item);
                }
                a.filterList(lista, exibidos, false, (parent, item) -> ui().item(parent, v(item, "nome"), v(item, "email"),
                    a.status(v(item, "perfil")) + " · " + (item.isNull("ativo") ? "Situação não informada"
                        : item.optBoolean("ativo") ? "Ativo" : "Inativo"), "users", () -> userDetails(item)));
            };
            situacao.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                    renderizar.run();
                }
                @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            });
            renderizar.run();
        }, mensagem, null);
    }

    void myProperties(){
        if (a.usaApiDoSite()) {
            consultarMeusImoveis();
            return;
        }
        TextView message = a.feedback(a.content);
        a.request(session -> a.api.listar("/api/v1/vinculos/meus", session), items -> {
            message.setVisibility(View.GONE);
            if (items.length() == 1 && items.optJSONObject(0) != null) {
                drawLinkedProperty(items.optJSONObject(0), this::returnToMyProperties);
            } else if (items.length() == 0) {
                a.title("Meus imóveis");
                note("Nenhum imóvel vinculado", "Consulte a imobiliária para verificar seu vínculo.");
            } else {
                a.title("Meus imóveis");
                a.filterList(a.content, items, false, (parent, item) -> ui().item(parent,
                        v(item,"identificacaoImovel"), "Desde " + a.date(v(item,"dataInicio")),
                        a.status(v(item,"papel")), "house", () -> linkedProperty(item)));
            }
        }, message, null);
    }
    private void consultarMeusImoveis() {
        TextView mensagem = a.feedback(a.content);
        Button atualizar = ui().addButton(a.content, "Atualizar vínculo", false, this::returnToMyProperties);
        atualizar.setEnabled(false);
        a.request(sessao -> a.api.listar("/api/v1/imoveis/meus", sessao), imoveis -> {
            atualizar.setEnabled(true);
            mensagem.setVisibility(View.GONE);
            if (imoveis.length() == 0) {
                note("Nenhum imóvel vinculado", "Consulte a imobiliária ou o proprietário responsável.");
            } else if (imoveis.length() == 1 && imoveis.optJSONObject(0) != null) {
                renderizarMeuImovel(imoveis.optJSONObject(0), this::returnToMyProperties);
            } else {
                a.title("Meus imóveis");
                for (int i = 0; i < imoveis.length(); i++) {
                    JSONObject item = imoveis.optJSONObject(i);
                    if (item == null) continue;
                    boolean ativo = "ATIVO".equals(item.optString("statusVinculo"));
                    ui().item(a.content, ativo ? v(item, "identificacao") : "Solicitação de vínculo",
                        "Código " + v(item, "codigo"), ativo ? "Ativo" : "Aguardando aprovação", "house",
                        () -> detalharMeuImovel(item));
                }
            }
        }, mensagem, atualizar);
    }

    private void detalharMeuImovel(JSONObject item) {
        a.detail("Meu imóvel", this::returnToMyProperties);
        renderizarMeuImovel(item, () -> detalharMeuImovel(item));
    }

    private void renderizarMeuImovel(JSONObject item, Runnable voltarDoHistorico) {
        boolean ativo = "ATIVO".equals(item.optString("statusVinculo"));
        String codigo = item.optString("codigo", "");
        if (!ativo) {
            LinearLayout card = ui().card(a.content);
            ui().addText(card, "Vínculo aguardando aprovação", 20, true);
            if (!codigo.isEmpty()) ui().addText(card, "Código do imóvel: " + codigo, 14, false);
            ui().addText(card, "O responsável pelo imóvel precisa aprovar sua solicitação.", 14, false);
            return;
        }

        String identificacao = item.optString("identificacao", "Meu imóvel");
        a.title(identificacao);
        LinearLayout dados = ui().card(a.content);
        ui().addText(dados, "Dados do vínculo", 17, true);
        ui().addText(dados, "Situação: Ativo", 14, false);
        adicionarDadoDoImovel(dados, item, "codigo", "Código do imóvel");
        adicionarDadoDoImovel(dados, item, "dataVinculo", "Vínculo desde");
        adicionarDadoDoImovel(dados, item, "dataInicioContrato", "Início do contrato");
        JSONObject endereco = item.optJSONObject("endereco");
        if (endereco != null) {
            String rua = endereco.optString("logradouro", "");
            String numero = endereco.optString("numero", "");
            String cidade = endereco.optString("cidade", "");
            String estado = endereco.optString("estado", "");
            if (!rua.isEmpty()) ui().addText(dados, rua + (numero.isEmpty() ? "" : ", " + numero), 14, false);
            if (!cidade.isEmpty()) ui().addText(dados, cidade + (estado.isEmpty() ? "" : " · " + estado), 14, false);
        }
        JSONArray proprietarios = item.optJSONArray("proprietarios");
        if (proprietarios != null) for (int i = 0; i < proprietarios.length(); i++) {
            String nome = proprietarios.optString(i, "");
            if (!nome.isEmpty()) ui().addText(dados, "Proprietário: " + nome, 14, false);
        }
        adicionarDadoDoImovel(dados, item, "imobiliaria", "Imobiliária");
        long id = item.optLong("id");
        if (id > 0) ui().addButton(a.content, "Ver histórico de ocorrências", false,
            () -> a.propertyOccurrenceHistory(id, identificacao, voltarDoHistorico));
    }

    private void adicionarDadoDoImovel(LinearLayout card, JSONObject item, String campo, String rotulo) {
        if (!item.has(campo) || item.isNull(campo)) return;
        String valor = item.optString(campo, "");
        if (!valor.isEmpty()) ui().addText(card, rotulo + ": " +
            (("dataVinculo".equals(campo) || "dataInicioContrato".equals(campo)) ? a.date(valor) : valor), 14, false);
    }

    private void returnToMyProperties() {
        a.select("PROPRIETARIO".equals(a.role) ? "imoveis" : "imovel");
    }

    private void linkedProperty(JSONObject item) {
        a.detail("Meu imóvel", this::returnToMyProperties);
        drawLinkedProperty(item, () -> linkedProperty(item));
    }

    private void drawLinkedProperty(JSONObject item, Runnable backFromHistory) {
        String name = v(item, "identificacaoImovel");
        long propertyId = item.optLong("imovelId");
        LinearLayout hero = ui().card(a.content);
        android.graphics.drawable.GradientDrawable gradient = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{Ui.NAVY, Ui.BLUE});
        gradient.setCornerRadius(ui().dp(20));
        hero.setBackground(gradient);
        hero.setGravity(android.view.Gravity.BOTTOM);
        hero.setMinimumHeight(ui().dp(150));
        hero.addView(ui().text(name, 22, Color.WHITE, true));
        if (propertyId > 0) hero.addView(ui().text("Imóvel nº " + propertyId, 14, Ui.SOFT_BLUE, false));

        LinearLayout details = ui().card(a.content);
        ui().addText(details, "Dados do vínculo", 17, true);
        ui().addText(details, "Perfil no imóvel: " + a.status(v(item, "papel")), 14, false);
        if (!item.optString("dataInicio", "").isEmpty()) {
            ui().divider(details);
            ui().space(details, 10);
            ui().addText(details, "Vínculo desde " + a.date(v(item, "dataInicio")), 14, false);
        }
        if (propertyId > 0) {
            ui().addButton(a.content, "Ver histórico de ocorrências", false,
                    () -> a.propertyOccurrenceHistory(propertyId, name, backFromHistory));
        }
    }
    void links(){
        if(!management())return;page("Vínculos entre contas e imóveis");ui().addButton(a.content,"Novo vínculo",true,this::linkForm);
        a.simpleList("/api/v1/vinculos",(parent,item)->ui().item(parent,v(item,"nomeUsuario"),v(item,"identificacaoImovel")+" · "+v(item,"papel"),v(item,"status"),"house",()->{
            if(!"ATIVO".equals(item.optString("status"))){note("Vínculo encerrado","O registro foi preservado.");return;}
            new AlertDialog.Builder(a).setTitle("Encerrar vínculo?").setMessage(v(item,"nomeUsuario")+" - "+v(item,"identificacaoImovel"))
                .setNegativeButton("Voltar",null).setPositiveButton("Encerrar",(d,w)->a.mutate(null,a.feedback(a.content),"/api/v1/vinculos/"+v(item,"id")+"/encerrar","PATCH",null,this::links)).show();
        }));
    }
    private void linkForm(){
        a.detail("Novo vínculo", this::links);TextView message=a.feedback(a.content);
        a.request(session->new JSONArray[]{a.api.listar("/api/v1/vinculos/participantes",session),a.api.listar("/api/v1/imoveis",session)},lists->{
            message.setVisibility(View.GONE);if(lists[0].length()==0||lists[1].length()==0){note("Cadastros necessários","Cadastre participante e imóvel antes do vínculo.");return;}
            Spinner person=select(a.content,"Participante",lists[0],"nome"),property=select(a.content,"Imóvel",lists[1],"identificacao");
            showLinkPropertyPreview(property, lists[1]);
            EditText begin=a.dateField("Início do vínculo");begin.setText(new SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new Date()));
            TextView result=a.feedback(a.content);result.setText("O papel corresponde ao perfil do cadastro.");
            Button save=ui().addButton(a.content,"Criar vínculo",true,()->{});save.setOnClickListener(view->{try{
                JSONObject user=lists[0].getJSONObject(person.getSelectedItemPosition());JSONObject body=new JSONObject().put("usuarioId",user.getLong("id")).put("imovelId",lists[1].getJSONObject(property.getSelectedItemPosition()).getLong("id")).put("papel",user.getString("perfil")).put("dataInicio",a.required(begin));
                a.mutate(save,result,"/api/v1/vinculos","POST",body,this::links);
            }catch(Exception e){result.setText("Confira participante, imóvel e data.");}});
        },message,null);
    }
    private void showLinkPropertyPreview(Spinner property, JSONArray properties) {
        LinearLayout card = ui().card(a.content);
        ui().addText(card, "Confira o imóvel", 16, true);
        TextView identification = ui().text("", 14, Ui.NAVY, true);
        TextView address = ui().text("", 14, Ui.MUTED, false);
        card.addView(identification);
        card.addView(address);
        TextView message = a.feedback(card);
        Map<Long, JSONObject> addresses = new HashMap<>();
        boolean[] loaded = {false};
        Runnable render = () -> {
            JSONObject selected = properties.optJSONObject(property.getSelectedItemPosition());
            if (selected == null) return;
            identification.setText(v(selected, "identificacao") + " · nº " + v(selected, "id"));
            long addressId = selected.optLong("enderecoId");
            JSONObject details = addresses.get(addressId);
            if (addressId <= 0) {
                address.setText("Endereço não informado.");
            } else if (details == null) {
                address.setText(loaded[0] ? "Endereço não disponível." : "Endereço vinculado nº " + addressId);
            } else {
                address.setText(v(details, "logradouro") + ", " + v(details, "numero") + "\n"
                        + v(details, "cidade") + " · " + v(details, "estado"));
            }
        };
        property.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                render.run();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {
                identification.setText("");
                address.setText("");
            }
        });
        render.run();
        a.request(session -> a.api.listar("/api/v1/enderecos", session), rows -> {
            for (int i = 0; i < rows.length(); i++) {
                JSONObject item = rows.optJSONObject(i);
                if (item != null) addresses.put(item.optLong("id"), item);
            }
            loaded[0] = true;
            render.run();
        }, message, null);
    }
    private void userDetails(JSONObject item){
        a.detail("Cadastro do usuário", this::users);ui().addText(a.content,v(item,"nome"),22,true);ui().addText(a.content,v(item,"email"),15,false);
        ui().addText(a.content,"Perfil: "+a.status(v(item,"perfil")),15,true);
        ui().addText(a.content,"Situação: "+(item.optBoolean("ativo",true)?"Ativo":"Inativo"),14,false);
        if (item.has("emailConfirmado")) ui().addText(a.content, item.optBoolean("emailConfirmado")
            ? "E-mail confirmado" : "E-mail aguardando confirmação", 14, false);
        if (item.has("senhaCadastrada")) ui().addText(a.content, item.optBoolean("senhaCadastrada")
            ? "Senha cadastrada" : "Senha não cadastrada", 14, false);
        addMaskedDocuments(item);
        ui().addButton(a.content,"Editar usuário",true,()->editUser(item));
        long id = item.optLong("id");
        long administratorId = a.account.optLong("id");
        if (admin() && item.optBoolean("ativo") && id > 0 && administratorId > 0 && id != administratorId) {
            Button deactivate = ui().addButton(a.content, "Desativar usuário", false, () -> {});
            deactivate.setOnClickListener(view -> new AlertDialog.Builder(a)
                    .setTitle("Desativar usuário?")
                    .setMessage("A conta perderá o acesso. O cadastro e a auditoria serão preservados.")
                    .setNegativeButton("Voltar", null)
                    .setPositiveButton("Desativar", (dialog, which) -> deactivateUser(item, deactivate))
                    .show());
        }
    }

    private void deactivateUser(JSONObject item, Button button) {
        TextView message = a.feedback(a.content);
        try {
            JSONObject body = userUpdate(item, item.getString("nome"), item.getString("email"),
                    item.getString("perfil"), false);
            a.mutate(button, message, "/api/v1/usuarios/" + item.getLong("id"), "PUT", body, this::users);
        } catch (JSONException error) {
            message.setText("Não foi possível confirmar os dados atuais desse cadastro.");
        }
    }

    private JSONObject userUpdate(JSONObject item, String name, String email, String role, boolean active) throws JSONException {
        if (a.usaApiDoSite()) return new JSONObject().put("nome", name).put("ativo", active);
        return new JSONObject().put("nome", name).put("email", email).put("perfil", role).put("ativo", active)
                .put("empresaId", item.isNull("empresaId") ? JSONObject.NULL : item.get("empresaId"));
    }
    private void editUser(JSONObject item){
        a.detail("Editar usuário", () -> userDetails(item));EditText name=ui().campoNome(a.content,"Nome");name.setText(v(item,"nome"));
        EditText email=ui().field(a.content,"E-mail",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);email.setText(v(item,"email"));
        addMaskedDocuments(item);
        String[] roles={"ADMINISTRADOR","GESTOR","PROPRIETARIO","INQUILINO","PRESTADOR"};
        Spinner role=a.spinner(a.content,"Perfil",new String[]{"Administrador","Gestor","Proprietário","Inquilino","Prestador"});
        int selectedRole = java.util.Arrays.asList(roles).indexOf(item.optString("perfil"));
        if (selectedRole >= 0) role.setSelection(selectedRole);
        Switch active=new Switch(a);active.setText("Usuário ativo");active.setChecked(item.optBoolean("ativo",true));a.content.addView(active);
        boolean self=item.optLong("id")==a.account.optLong("id");
        role.setEnabled(false);
        if (a.usaApiDoSite()) email.setEnabled(false);
        active.setEnabled(!self);
        TextView message=a.feedback(a.content);message.setText("As alterações ficam registradas na auditoria. Senha não é exibida nesta tela.");
        Button save=ui().addButton(a.content,"Salvar usuário",true,()->{});save.setOnClickListener(view->{try{
            String address=a.required(email);if(!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches())throw new IllegalArgumentException();
            JSONObject body=userUpdate(item,a.required(name),address,selectedRole < 0 ? item.optString("perfil") : roles[role.getSelectedItemPosition()],active.isChecked());
            new AlertDialog.Builder(a).setTitle("Confirmar alteração").setMessage("Salvar cadastro como "+role.getSelectedItem()+"?").setNegativeButton("Voltar",null)
                .setPositiveButton("Salvar",(d,w)->a.mutate(save,message,"/api/v1/usuarios/"+v(item,"id"),"PUT",body,this::users)).show();
        }catch(Exception e){message.setText("Informe nome e e-mail válido.");}});
    }

    private void addMaskedDocuments(JSONObject item) {
        TextView documents = a.feedback(a.content);
        documents.setVisibility(View.GONE);
        long companyId = item.optLong("empresaId", 0);
        Button show = ui().addButton(a.content, "Ver documentos mascarados", false, () -> {});
        show.setOnClickListener(view -> {
            if (documents.getVisibility() == View.VISIBLE) {
                documents.setText("");
                documents.setVisibility(View.GONE);
                show.setText("Ver documentos mascarados");
                return;
            }
            if (item.has("tipoPessoa") && item.has("documentoMascarado")) {
                String type = item.optString("tipoPessoa");
                String masked = item.optString("documentoMascarado", "");
                if ("PF".equals(type)) {
                    documents.setText("CPF: " + (masked.matches("\\*{3}\\.\\*{3}\\.\\*{3}-[0-9]{2}")
                            ? masked : "não disponível"));
                } else if ("PJ".equals(type)) {
                    documents.setText("CNPJ: " + (masked.matches("\\*{2}\\.\\*{3}\\.\\*{3}/\\*{4}-[0-9]{2}")
                            ? masked : "não disponível"));
                } else {
                    documents.setText("Documento: não disponível");
                }
                documents.setVisibility(View.VISIBLE);
                show.setText("Ocultar documentos");
                return;
            }
            if (item.has("cpfMascarado") || item.has("cnpjMascarado")) {
                String cpf = item.optString("cpfMascarado", "");
                String cnpj = item.optString("cnpjMascarado", "");
                documents.setText("CPF: " + (cpf.matches("\\*{3}\\.[0-9]{3}\\.[0-9]{3}-\\*{2}") ? cpf : "não disponível")
                    + "\nCNPJ: " + (cnpj.matches("\\*{2}\\.\\*{3}\\.\\*{3}/[A-Z0-9]{4}-\\*{2}") ? cnpj : "não disponível"));
                documents.setVisibility(View.VISIBLE);
                show.setText("Ocultar documentos");
                return;
            }
            String cpf = "CPF: " + maskedDocument(item.optString("cpf"), 11);
            documents.setVisibility(View.VISIBLE);
            documents.setText(cpf + (companyId > 0 ? "\nCNPJ: consultando…" : "\nCNPJ: sem empresa vinculada"));
            show.setText("Ocultar documentos");
            if (companyId > 0) {
                show.setEnabled(false);
                a.request(session -> {
                    JSONObject company = a.api.consultar("/api/v1/empresas/" + companyId, session);
                    return maskedDocument(company.optString("cnpj"), 14);
                }, cnpj -> {
                    documents.setText(cpf + "\nCNPJ: " + cnpj);
                    show.setEnabled(true);
                }, documents, show);
            }
        });
    }

    private static String maskedDocument(String value, int expectedLength) {
        String digits = value.replaceAll("[^0-9]", "");
        if (digits.length() != expectedLength) return "não disponível";
        return (expectedLength == 11 ? "***.***.***-" : "**.***.***/****-")
                + digits.substring(digits.length() - 2);
    }

    void occurrenceActions(JSONObject item){
        if(!management())return;String state=item.optString("status");
        if(Arrays.asList("CONCLUIDA","ENCERRADA","CANCELADA").contains(state))return;
        ui().addButton(a.content,"Editar ocorrência",false,()->{
            a.detail("Editar ocorrência", () -> a.occurrenceDetail(item));EditText description=ui().field(a.content,"Descrição",InputType.TYPE_CLASS_TEXT);description.setText(v(item,"descricao"));
            EditText category=ui().field(a.content,"Categoria",InputType.TYPE_CLASS_TEXT);category.setText(v(item,"categoria"));
            TextView message=a.feedback(a.content);message.setText("");Button save=ui().addButton(a.content,"Salvar ocorrência",true,()->{});
            save.setOnClickListener(view->{try{JSONObject body=new JSONObject().put("descricao",a.required(description)).put("categoria",a.required(category));
                a.mutate(save,message,"/api/v1/ocorrencias/"+v(item,"id"),"PUT",body,()->a.select("ocorrencias"));
            }catch(Exception e){message.setText("Informe descrição e categoria.");}});
        });
        String action="PAUSADA".equals(state)?"retomar":"pausar";
        ui().addButton(a.content,"PAUSADA".equals(state)?"Continuar ocorrência":"Pausar ocorrência",false,()->
            a.mutate(null,a.feedback(a.content),"/api/v1/ocorrencias/"+v(item,"id")+"/"+action,"POST",null,()->a.select("ocorrencias")));
        ui().addButton(a.content,"Cancelar ocorrência",false,()->new AlertDialog.Builder(a).setTitle("Cancelar ocorrência?")
            .setMessage("A ocorrência e os logs continuam disponíveis para consulta.").setNegativeButton("Voltar",null)
            .setPositiveButton("Cancelar ocorrência",(d,w)->a.mutate(null,a.feedback(a.content),"/api/v1/ocorrencias/"+v(item,"id")+"/cancelar","POST",null,()->a.select("ocorrencias"))).show());
    }

    void contractForm(JSONObject item){
        if(!management())return;
        a.detail(item==null?"Novo contrato":"Editar contrato", item == null ? a::contracts : () -> a.contractDetail(item));
        TextView loading=a.feedback(a.content);
        a.request(session -> new JSONArray[]{a.api.listar("/api/v1/imoveis",session),a.api.listar("/api/v1/vinculos/participantes",session)},lists -> {
            loading.setVisibility(View.GONE);
            JSONArray owners=new JSONArray(),tenants=new JSONArray();
            for(int i=0;i<lists[1].length();i++){JSONObject user=lists[1].optJSONObject(i);if(user.has("ativo")&&!user.optBoolean("ativo"))continue;
                if("PROPRIETARIO".equals(user.optString("perfil")))owners.put(user);if("INQUILINO".equals(user.optString("perfil")))tenants.put(user);}
            if (item != null) {
                includeCurrentParticipant(owners, item.optLong("proprietarioId"), "Proprietário atual");
                includeCurrentParticipant(tenants, item.optLong("inquilinoId"), "Inquilino atual");
            }
            if(lists[0].length()==0||owners.length()==0||tenants.length()==0){note("Cadastros necessários","É necessário ter imóvel, proprietário e inquilino cadastrados para criar um contrato.");return;}
            EditText number=ui().field(a.content,"Número do contrato",InputType.TYPE_CLASS_TEXT);
            Spinner property=select(a.content,"Imóvel",lists[0],"identificacao");
            Spinner owner=select(a.content,"Proprietário",owners,"nome"),tenant=select(a.content,"Inquilino",tenants,"nome");
            EditText start=a.dateField("Data inicial"),end=a.dateField("Data final");
            EditText rent=ui().field(a.content,"Aluguel mensal (R$)",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
            EditText day=ui().field(a.content,"Dia de vencimento (1 a 31)",InputType.TYPE_CLASS_NUMBER);
            EditText deposit=ui().field(a.content,"Caução (R$)",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
            EditText index=ui().field(a.content,"Índice de reajuste",InputType.TYPE_CLASS_TEXT);
            EditText notes=ui().field(a.content,"Observações",InputType.TYPE_CLASS_TEXT);
            deposit.setText("0");index.setText("IPCA");
            if(item!=null){number.setText(v(item,"numeroContrato"));number.setEnabled(false);
                choose(property,lists[0],item.optLong("imovelId"));choose(owner,owners,item.optLong("proprietarioId"));choose(tenant,tenants,item.optLong("inquilinoId"));
                start.setText(item.optString("dataInicio"));end.setText(item.optString("dataFim"));rent.setText(item.optString("valorAluguel"));day.setText(item.optString("diaVencimento"));
                deposit.setText(item.isNull("valorCaucao") ? "0" : item.optString("valorCaucao"));index.setText(item.optString("indiceReajuste","IPCA"));notes.setText(item.optString("observacao",""));}
            TextView message=a.feedback(a.content);message.setText("");
            Button save=ui().addButton(a.content,"Salvar contrato",true,() -> {});
            save.setOnClickListener(view -> {try{
                int due=Integer.parseInt(a.required(day));BigDecimal amount=decimal(rent),guarantee=decimal(deposit);
                if(due<1||due>31||amount.signum()<=0||guarantee.signum()<0||a.required(end).compareTo(a.required(start))<0)throw new IllegalArgumentException();
                long ownerId=owners.getJSONObject(owner.getSelectedItemPosition()).getLong("id"),tenantId=tenants.getJSONObject(tenant.getSelectedItemPosition()).getLong("id");
                if(ownerId==tenantId)throw new IllegalArgumentException();
                JSONObject body=new JSONObject();body.put("numeroContrato",a.required(number));body.put("imovelId",lists[0].getJSONObject(property.getSelectedItemPosition()).getLong("id"));
                body.put("proprietarioId",ownerId);body.put("inquilinoId",tenantId);body.put("dataInicio",a.required(start));body.put("dataFim",a.required(end));
                body.put("valorAluguel",amount);body.put("valorCaucao",guarantee);body.put("diaVencimento",due);body.put("indiceReajuste",index.getText().toString().trim());
                body.put("observacao",notes.getText().toString().trim());body.put("status",item==null?"ATIVO":item.optString("status","ATIVO"));
                a.mutate(save,message,"/api/v1/contratos"+(item==null?"":"/"+v(item,"id")),item==null?"POST":"PUT",body,a::contracts);
            }catch(Exception error){message.setText("Confira os participantes, as datas, o aluguel, a caução e o dia de vencimento.");}});
        },loading,null);
    }
    private void includeCurrentParticipant(JSONArray participants, long id, String label) {
        if (id <= 0) return;
        for (int i = 0; i < participants.length(); i++) {
            if (participants.optJSONObject(i).optLong("id") == id) return;
        }
        java.util.Map<String, Object> current = new java.util.HashMap<>();
        current.put("id", id);
        current.put("nome", label);
        participants.put(new JSONObject(current));
    }

    private BigDecimal decimal(EditText field){BigDecimal value=new BigDecimal(field.getText().toString().trim().replace(",","."));if(value.scale()>2)throw new IllegalArgumentException();return value;}
    private Spinner select(LinearLayout parent,String title,JSONArray items,String label){String[] names=new String[items.length()];for(int i=0;i<names.length;i++)names[i]=v(items.optJSONObject(i),label)+" · nº "+v(items.optJSONObject(i),"id");return a.spinner(parent,title,names);}
    private void choose(Spinner spinner,JSONArray list,long id){for(int i=0;i<list.length();i++)if(list.optJSONObject(i).optLong("id")==id)spinner.setSelection(i);}

    private JSONArray allAudit(String session) throws Exception {
        JSONArray all=new JSONArray();
        for(int page=0;page<1000;page++){
            if(Thread.currentThread().isInterrupted())throw new InterruptedException();
            JSONObject result=a.api.consultar("/api/v1/auditoria?pagina="+page+"&tamanho=100",session);
            JSONArray rows=result.optJSONArray("content");if(rows==null)throw new IllegalStateException("Resposta inválida de auditoria");
            for(int i=0;i<rows.length();i++)all.put(rows.getJSONObject(i));
            if(result.optBoolean("last",false)||rows.length()==0)return all;
        }
        throw new IllegalStateException("Volume de auditoria excede a consulta disponível no aplicativo");
    }
    void audit(){
        if(!admin())return;
        a.detail("Histórico de auditoria", () -> a.select("inicio"));
        note("Histórico preservado","A consulta e a exportação não alteram os registros. Não existe opção de editar ou apagar logs no aplicativo.");
        TextView message=a.feedback(a.content);
        a.request(session -> {JSONArray rows=allAudit(session);JSONArray users=a.api.listar("/api/v1/usuarios",session);return new JSONArray[]{rows,users};},lists -> {
            message.setVisibility(View.GONE);auditRows=lists[0];people.clear();
            for(int i=0;i<lists[1].length();i++){JSONObject user=lists[1].optJSONObject(i);people.put(user.optLong("id"),user);}
            LinkedHashSet<String> options=new LinkedHashSet<>();options.add("Todas");for(int i=0;i<auditRows.length();i++)options.add(auditRows.optJSONObject(i).optString("acao"));
            LinearLayout filters = ui().card(a.content);
            ui().addText(filters, "Filtros", 16, true);
            Spinner action=a.spinner(filters,"Ação",options.toArray(new String[0]));
            Spinner period=a.spinner(filters,"Período",new String[]{"Todo o período","Últimos 7 dias","Últimos 30 dias"});
            EditText search=ui().field(filters,"Buscar por usuário, ação ou entidade",InputType.TYPE_CLASS_TEXT);
            LinearLayout result=ui().column();
            Runnable render=() -> {exportAction=action.getSelectedItem().toString();exportPeriod=period.getSelectedItem().toString();exportSearch=search.getText().toString().trim();drawAudit(result,filter(auditRows,exportAction,exportPeriod,exportSearch),0);};
            ui().addButton(filters,"Aplicar filtros",true,render);
            ui().addButton(filters,"Exportar seleção em CSV",false,() -> {
                exportAction=action.getSelectedItem().toString();exportPeriod=period.getSelectedItem().toString();exportSearch=search.getText().toString().trim();
                Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/csv").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"nexora-auditoria.csv");a.startActivityForResult(intent,701);
            });
            a.content.addView(result);render.run();
        },message,null);
    }
    JSONArray filter(JSONArray rows,String action,String period,String search){
        JSONArray result=new JSONArray();Calendar threshold=Calendar.getInstance();int days=period.contains("7")?7:period.contains("30")?30:0;threshold.add(Calendar.DAY_OF_YEAR,-days);
        for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);
            if(!"Todas".equals(action)&&!action.equals(row.optString("acao")))continue;
            if(days>0){Date date=parse(row.optString("dataHora"));if(date==null||date.before(threshold.getTime()))continue;}
            String text=(author(row)+" "+row.optString("acao")+" "+row.optString("entidadeAfetada")+" "+row.optString("identificadorRegistroAfetado")).toLowerCase(Locale.ROOT);
            if(!text.contains(search.toLowerCase(Locale.ROOT)))continue;result.put(row);
        }return result;
    }
    private Date parse(String value){try{SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss",Locale.ROOT);f.setLenient(false);return f.parse(value.substring(0,19));}catch(Exception e){return null;}}
    private Date occurrenceDate(String value){try{if(value.length()<19)return null;SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss",Locale.ROOT);f.setLenient(false);f.setTimeZone(TimeZone.getTimeZone("UTC"));return f.parse(value.substring(0,19));}catch(Exception e){return null;}}
    private String author(JSONObject row){JSONObject user=people.get(row.optLong("usuarioId",-1));return user==null?"Usuário "+v(row,"usuarioId"):user.optString("nome");}
    private void drawAudit(LinearLayout parent,JSONArray rows,int page){
        parent.removeAllViews();
        LinkedHashMap<String,Integer> actions=new LinkedHashMap<>(),months=new LinkedHashMap<>(),actors=new LinkedHashMap<>(),profiles=new LinkedHashMap<>();
        Set<Long> userIds = new HashSet<>();
        for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);add(actions,row.optString("acao","Sem ação"));add(actors,author(row));
            long userId = row.optLong("usuarioId");
            if (userId > 0) userIds.add(userId);
            String date=row.optString("dataHora");if(date.length()>=7)add(months,date.substring(0,7));
            JSONObject user=people.get(row.optLong("usuarioId",-1));add(profiles,user==null?"Não identificado":a.status(user.optString("perfil")));}
        ui().addText(parent, "Resumo da seleção", 18, true);
        metricRow(parent, "Registros na seleção", String.valueOf(rows.length()), "Usuários distintos",
                String.valueOf(userIds.size()), ui().softBlue(), Ui.BLUE);
        if (rows.length() == 0) {
            ui().addText(parent,"Nenhum registro para os filtros escolhidos.",14,false);
            return;
        }
        chart(parent,"Ações por tipo",top(actions,6),Ui.BLUE);
        chart(parent,"Top 5 usuários",top(actors,5),Ui.BLUE);
        chart(parent,"Ações por perfil atual do usuário",profiles,Ui.GREEN);
        TreeMap<String,Integer> ordered=new TreeMap<>(months);
        while(ordered.size()>6)ordered.pollFirstEntry();
        chart(parent,"Tendência mensal (até 6 meses)",ordered,Ui.BLUE);
        ui().addText(parent,"Registros - página "+(page+1),18,true);
        int end=Math.min(rows.length(),(page+1)*20);for(int i=page*20;i<end;i++)auditItem(parent,rows.optJSONObject(i));
        if(page>0)ui().addButton(parent,"Anterior",false,() -> drawAudit(parent,rows,page-1));
        if(end<rows.length())ui().addButton(parent,"Próxima",false,() -> drawAudit(parent,rows,page+1));
        ui().addText(parent,"O perfil acima é o cadastro atual do autor. O log existente não guarda o perfil histórico de cada evento.",12,false);
    }
    private void auditItem(LinearLayout parent,JSONObject item){ui().item(parent,a.status(v(item,"acao")),author(item)+" · "+v(item,"entidadeAfetada")+"\n"+v(item,"dataHora"),"Registro "+v(item,"identificadorRegistroAfetado"),"shield",() -> {
        a.detail("Detalhe da auditoria", this::audit);String[][] fields={{"id","Identificador do log"},{"acao","Ação"},{"usuarioId","Usuário"},{"dataHora","Data e hora"},{"entidadeAfetada","Entidade"},{"identificadorRegistroAfetado","Registro afetado"},{"origem","Origem"},{"valorAnterior","Antes"},{"valorNovo","Depois"}};
        for(String[] field:fields){ui().addText(a.content,field[1],13,true);TextView text=ui().text(v(item,field[0]),14,Ui.MUTED,false);text.setTextIsSelectable(true);a.content.addView(text);ui().space(a.content,12);}
        ui().addButton(a.content,"Voltar ao histórico",false,this::audit);
    });}
    void exportAudit(Uri target){
        if(!admin())return;
        TextView message=a.feedback(a.content);String action=exportAction,period=exportPeriod,search=exportSearch;
        a.request(session -> {JSONArray rows=filter(allAudit(session),action,period,search);
            try(OutputStream out=a.getContentResolver().openOutputStream(target,"wt")){
                if(out==null)throw new IllegalStateException();out.write(new byte[]{(byte)0xef,(byte)0xbb,(byte)0xbf});
                out.write("id;data_hora;usuario_id;acao;entidade;registro;origem;valor_anterior;valor_novo\r\n".getBytes(StandardCharsets.UTF_8));
                String[] keys={"id","dataHora","usuarioId","acao","entidadeAfetada","identificadorRegistroAfetado","origem","valorAnterior","valorNovo"};
                for(int i=0;i<rows.length();i++){StringBuilder line=new StringBuilder();JSONObject row=rows.getJSONObject(i);for(String key:keys){if(line.length()>0)line.append(';');line.append(csv(v(row,key)));}line.append("\r\n");out.write(line.toString().getBytes(StandardCharsets.UTF_8));}
            }return rows.length();
        },total -> message.setText("CSV salvo com "+total+" registros. Os logs permanecem preservados."),message,null);
    }
    static String csv(String value){String clean=value==null?"":value;String trimmed=clean.trim();if(!trimmed.isEmpty()&&"=+-@".indexOf(trimmed.charAt(0))>=0)clean="'"+clean;return "\""+clean.replace("\"","\"\"")+"\"";}
    private void add(Map<String,Integer> map,String key){map.put(key,map.getOrDefault(key,0)+1);}
    private Map<String,Integer> top(Map<String,Integer> map,int limit){LinkedHashMap<String,Integer> result=new LinkedHashMap<>();map.entrySet().stream().sorted((x,y)->Integer.compare(y.getValue(),x.getValue())).limit(limit).forEach(e -> result.put(e.getKey(),e.getValue()));return result;}

    void notifications(){
        a.detail("Notificações", a::dashboard);
        TextView message = a.feedback(a.content);
        message.setText("Carregando notificações…");
        a.request(session -> a.api.listar("/api/v1/notificacoes", session), items -> {
            message.setVisibility(View.GONE);
            if (items.length() == 0) {
                ui().info(a.content, "Nenhuma notificação recebida",
                        "As notificações da sua conta aparecerão aqui.", "bell");
                return;
            }
            List<JSONObject> today = new ArrayList<>();
            List<JSONObject> earlier = new ArrayList<>();
            List<JSONObject> undated = new ArrayList<>();
            SimpleDateFormat day = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            String currentDay = day.format(new Date());
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                if (item == null) continue;
                Date dated = notificationDate(item.optString("dataCriacao"));
                if (dated == null) undated.add(item);
                else if (currentDay.equals(day.format(dated))) today.add(item);
                else earlier.add(item);
            }
            notificationGroup("Hoje", today, true);
            notificationGroup("Anteriores", earlier, false);
            notificationGroup("Sem data", undated, false);
        }, message, null);
    }

    private Date notificationDate(String timestamp) {
        if (!timestamp.matches(".*(?:Z|[+-]\\d{2}:\\d{2})$")) return parse(timestamp);
        String normalized = timestamp.replaceFirst("\\.\\d+(?=Z|[+-])", "");
        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ROOT);
        parser.setLenient(false);
        try {
            return parser.parse(normalized);
        } catch (java.text.ParseException error) {
            return null;
        }
    }

    private void notificationGroup(String heading, List<JSONObject> items, boolean today) {
        if (items.isEmpty()) return;
        ui().addText(a.content, heading, 14, true);
        SimpleDateFormat format = new SimpleDateFormat(today ? "HH:mm" : "dd/MM/yyyy · HH:mm",
                Locale.forLanguageTag("pt-BR"));
        for (JSONObject item : items) {
            boolean unread = !item.optBoolean("lida");
            String title = v(item, "titulo");
            Date date = notificationDate(item.optString("dataCriacao"));
            String time = date == null ? "Data não informada" : format.format(date);
            LinearLayout card = ui().card(a.content);
            if (unread) card.setBackground(ui().background(ui().softBlue(), 20));
            LinearLayout row = ui().row();
            Ui.Icon bell = new Ui.Icon(a, "bell", unread ? Ui.BLUE : Ui.MUTED);
            bell.setBackground(ui().background(ui().paper(), 20));
            row.addView(bell, new LinearLayout.LayoutParams(ui().dp(40), ui().dp(40)));
            LinearLayout details = ui().column();
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, -2, 1);
            size.leftMargin = ui().dp(12);
            row.addView(details, size);
            details.addView(ui().text(title, 15, Ui.NAVY, unread));
            ui().space(details, 3);
            details.addView(ui().text(time, 13, Ui.MUTED, false));
            if (unread) {
                View dot = new View(a);
                dot.setBackground(ui().background(Ui.ORANGE, 5));
                row.addView(dot, new LinearLayout.LayoutParams(ui().dp(9), ui().dp(9)));
            }
            card.addView(row);
            card.setContentDescription(title + ". " + time + ". " + (unread ? "Não lida" : "Lida"));
            card.setFocusable(true);
            card.setOnClickListener(view -> openNotification(item, unread));
        }
    }

    private void openNotification(JSONObject item, boolean unread) {
        long id = item.optLong("id");
        if (unread && id > 0) {
            a.mutate(null, a.feedback(a.content), "/api/v1/notificacoes/" + id + "/lida", "PATCH", null,
                    () -> openNotification(item, false));
            return;
        }
        a.detail("Notificação", this::notifications);
        note(v(item, "titulo"), v(item, "mensagem"));
    }
    void profileGuide(Runnable back) {
        a.detail("Guia do seu perfil", back);
        ui().addText(a.content, "Orientações — " + a.roleName(), 20, true);
        switch (a.role) {
            case "ADMINISTRADOR":
                note("Cadastro de usuários",
                    a.usaApiDoSite()
                        ? "Abra Usuários para cadastrar um gestor com a imobiliária ou um proprietário. Informe e-mail, senha inicial e o documento solicitado. O proprietário confirma o e-mail antes de entrar."
                        : "Abra Usuários para cadastrar uma conta ou consultar os dados de uma conta existente.");
                note("Imóveis, vínculos e contratos",
                    "Em Mais, abra Vínculos para associar uma conta a um imóvel. Em Imóveis, abra o imóvel para revisar seus dados e aprovar vínculos pendentes. Em Contratos, consulte os participantes, a vigência e o valor do aluguel.");
                note("Ocorrências e auditoria",
                    "Em Mais, consulte Ocorrências, Orçamentos e Ordens de serviço. Em Auditoria, filtre os registros, abra uma ação para ver seus detalhes ou use Exportar seleção em CSV.");
                break;
            case "GESTOR":
                note("Imóveis e participantes",
                    "Abra Imóveis e selecione o imóvel para consultar seus dados e aprovar vínculos pendentes. Em Mais → Vínculos, use Novo vínculo para associar um participante ao imóvel.");
                note("Manutenção",
                    "Abra Ocorrências, filtre pela situação e selecione um registro para acompanhar o andamento. Em Mais, consulte Orçamentos, Ordens de serviço e Prestadores.");
                note("Contratos de locação",
                    "Abra Mais → Contratos e selecione um contrato para conferir participantes, datas e valor do aluguel.");
                break;
            case "INQUILINO":
                note("Meu imóvel",
                    "Abra Meu imóvel para conferir seu vínculo. Se estiver pendente, aguarde a aprovação. Quando estiver ativo, use Ver histórico de ocorrências para consultar os registros do imóvel.");
                note("Registrar ocorrência",
                    "Toque no botão +, confirme o imóvel, selecione a categoria e descreva o problema. Você pode anexar uma imagem com Escolher foto ou Tirar foto. Toque em Registrar ocorrência.");
                note("Acompanhar manutenção",
                    "Abra Ocorrências, filtre pela situação e toque em um registro. Quando houver anexos, use Ver fotos da ocorrência. Consulte o sino para ver suas notificações.");
                break;
            case "PROPRIETARIO":
                note("Imóveis vinculados",
                    "Abra Imóveis e selecione um imóvel para conferir os dados do vínculo. Use Ver histórico de ocorrências para consultar os registros disponíveis para aquele imóvel.");
                note("Consultar orçamentos",
                    "Abra Orçamentos, selecione o registro e confira valor, validade e prazo estimado. Quando a ação estiver disponível, use Aprovar orçamento ou Reprovar orçamento.");
                break;
            case "PRESTADOR":
                if (a.usaApiDoSite()) note("Solicitações de orçamento",
                    "Em Início, abra Solicitações de orçamento. Selecione um pedido da gestão, informe valor e prazos e envie a proposta para avaliação.");
                note("Categorias de serviço",
                    "Abra Perfil → Minhas categorias para consultar e atualizar os tipos de serviço que você oferece.");
                note("Ordens e agenda",
                    a.usaApiDoSite()
                        ? "Abra Ordens ou Agenda para consultar seus serviços. No detalhe, use Agendar visita ou Remarcar visita para definir data e horário. Durante o atendimento, registre o início, as observações e a conclusão."
                        : "As abas Ordens e Agenda ainda estão em preparação.");
                break;
            default:
                break;
        }
        String profilePath = management() ? "Mais → Meu perfil" : "Perfil";
        if (a.usaApiDoSite()) {
            note("Dados pessoais e senha",
                "Abra " + profilePath + " → Editar dados pessoais para revisar seus dados. "
                    + "Se trocar o e-mail, confirme o novo endereço pelo link recebido. "
                    + "Para recuperar a senha, use Esqueci minha senha na tela de entrada.");
        }
        note("Ajuda e acessibilidade",
            "Abra " + profilePath + " → Ajuda e suporte para consultar o contato cadastrado e ajustar tema, texto e contraste.");
    }

    void help(){
        page("Ajuda e acessibilidade");
        ui().addButton(a.content, "Guia do seu perfil", false, () -> profileGuide(this::help));
        note("Contato oficial do Nexora", "suporte@nexora.com\n(34) 3234-0000");
        ui().addText(a.content,
            "O Nexora é um projeto acadêmico. Os contatos são ilustrativos e não oferecem atendimento.", 14, false);
        android.content.SharedPreferences prefs=a.getSharedPreferences("acessibilidade",0);
        ui().space(a.content, 12);
        ui().addText(a.content, "Aparência e acessibilidade", 16, true);
        Switch theme = new Switch(a);
        theme.setText("Tema escuro");
        theme.setTextSize(15 * ui().fontScale());
        theme.setMinHeight(ui().dp(48));
        theme.setChecked(Ui.darkMode(a));
        a.content.addView(theme);
        theme.setOnCheckedChangeListener((button, dark) -> {
            prefs.edit().putBoolean("temaEscuro", dark).apply();
            help();
        });
        ui().space(a.content, 12);
        ui().addButton(a.content, "Ajustar texto e contraste", false, this::appearancePreview);
        ui().addText(a.content,"Suas preferências ficam salvas somente neste dispositivo. A ampliação de fonte do Android também é respeitada.",14,false);
    }

    private void appearancePreview() {
        a.detail("Texto e contraste", this::help);
        android.content.SharedPreferences prefs = a.getSharedPreferences("acessibilidade", 0);
        String[] sizes = {"Padrão do Android", "Média", "Maior"};
        ui().addText(a.content, "Tamanho do texto", 16, true);
        TextView selectedSize = ui().text("", 14, Ui.BLUE, true);
        a.content.addView(selectedSize);
        LinearLayout scale = ui().row();
        TextView small = ui().text("A", 14, Ui.NAVY, false);
        TextView large = ui().text("A", 25, Ui.NAVY, true);
        small.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        large.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        scale.addView(small);
        SeekBar slider = new SeekBar(a);
        slider.setContentDescription("Tamanho do texto");
        slider.setMax(sizes.length - 1);
        slider.setProgress(Ui.textSizeLevel(a));
        slider.setKeyProgressIncrement(1);
        scale.addView(slider, new LinearLayout.LayoutParams(0, ui().dp(48), 1));
        scale.addView(large);
        a.content.addView(scale);
        Switch contrast = new Switch(a);
        contrast.setText("Alto contraste");
        contrast.setTextSize(15 * ui().fontScale());
        contrast.setChecked(prefs.getBoolean("contraste", false));
        contrast.setMinHeight(ui().dp(48));
        a.content.addView(contrast);
        ui().space(a.content, 14);
        ui().addText(a.content, "Prévia", 16, true);
        LinearLayout preview = ui().column();
        a.content.addView(preview);
        Runnable render = () -> {
            int level = slider.getProgress();
            selectedSize.setText(sizes[level]);
            if (android.os.Build.VERSION.SDK_INT >= 30) slider.setStateDescription(sizes[level]);
            else slider.setContentDescription("Tamanho do texto — " + sizes[level]);
            Ui sample = new Ui(a, level, contrast.isChecked());
            preview.removeAllViews();
            LinearLayout card = sample.card(preview);
            sample.addText(card, "Acompanhe seu imóvel", 18, true);
            card.addView(sample.text("Consulte o andamento dos seus pedidos de manutenção.", 14, Ui.MUTED, false));
            sample.space(card, 12);
            Button button = sample.button("Exemplo de botão", true);
            button.setClickable(false);
            button.setFocusable(false);
            card.addView(button, new LinearLayout.LayoutParams(-1, -2));
        };
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) { render.run(); }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        contrast.setOnCheckedChangeListener((button, checked) -> render.run());
        render.run();
        ui().addButton(a.content, "Aplicar alterações", true, () -> {
            prefs.edit().putInt("tamanhoTexto", slider.getProgress())
                    .putBoolean("contraste", contrast.isChecked()).remove("fontes").apply();
            help();
        });
    }
    void settings(){
        if(!admin())return;
        page("Configurações do sistema");
        note("Plataforma Nexora","API compartilhada: "+NexoraApi.BASE);
        TextView message=a.feedback(a.content);
        a.request(session->a.api.consultar("/api/v1/configuracoes",session),data->{
            message.setVisibility(View.GONE);
            EditText name=ui().field(a.content,"Nome da plataforma",InputType.TYPE_CLASS_TEXT);name.setText(data.optString("nomePlataforma","NEXORA"));
            EditText email=ui().field(a.content,"E-mail de suporte",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);email.setText(data.optString("emailSuporte",""));
            EditText phone=ui().field(a.content,"Telefone de suporte",InputType.TYPE_CLASS_PHONE);phone.setText(data.optString("telefoneSuporte",""));
            EditText zone=ui().field(a.content,"Fuso horário padrão",InputType.TYPE_CLASS_TEXT);zone.setText(data.optString("fusoHorario","America/Sao_Paulo"));
            TextView result=a.feedback(a.content);result.setText("");Button save=ui().addButton(a.content,"Salvar configurações",true,()->{});
            save.setOnClickListener(view->{try{String address=email.getText().toString().trim();if(!address.isEmpty()&&!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches())throw new IllegalArgumentException();
                JSONObject body=new JSONObject().put("nomePlataforma",a.required(name)).put("emailSuporte",address).put("telefoneSuporte",phone.getText().toString().trim()).put("fusoHorario",a.required(zone));
                a.mutate(save,result,"/api/v1/configuracoes","PUT",body,this::settings);
            }catch(Exception error){result.setText("Confira o nome, o e-mail e o fuso horário.");}});
        },message,null);
        ui().addButton(a.content,"Status da API",true,this::apiStatus);
        ui().addButton(a.content,"Perfis e permissões",false,a::security);
        ui().addButton(a.content,"Empresas",false,this::companies);
        ui().addButton(a.content,"Histórico de auditoria",false,this::audit);
        ui().addButton(a.content,"Ajuda e acessibilidade",false,this::help);
        note("Segurança e permissões","Os perfis são conferidos no servidor. Esta tela não permite desativar a auditoria nem conceder acesso por uma seleção local.");
        note("Preservação dos logs","Não existe limpeza do histórico ou exclusão automática após 24 meses. Alterações nas proteções do PostgreSQL exigem revisão separada e autorização.");
    }
}
