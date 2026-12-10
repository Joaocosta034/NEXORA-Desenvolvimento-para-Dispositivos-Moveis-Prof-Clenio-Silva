package com.nexora.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    NexoraApi api = new NexoraApi();
    Ui ui;
    String token;
    JSONObject account;
    String role = "";
    private String tab = "inicio";
    private int generation;
    private boolean saving;
    private LinearLayout root;
    LinearLayout content;
    private FrameLayout frame;
    private Runnable backAction;
    AdminArea admin;
    private CadastroPublico cadastro;
    private EvidenciasOcorrencia capturaOcorrencia;
    private String legendaAmbiente = "Ambiente online · Railway";
    private CadastroPublico cadastroOnline;
    interface Operation<T> { T run(String session) throws Exception; }
    interface Result<T> { void accept(T value); }
    interface RenderItem { void draw(LinearLayout parent, JSONObject item); }

    @Override public void onCreate(Bundle saved) {
        applyAppearance();
        super.onCreate(saved);
        ui = new Ui(this);
        admin = new AdminArea(this);
        String homologacao = getString(R.string.nexora_homologacao_url);
        if (!homologacao.isEmpty()) {
            api = new NexoraApi(homologacao);
            cadastro = new CadastroPublico(this, this::login);
            legendaAmbiente = "Ambiente de homologação";
        } else if (getResources().getBoolean(R.bool.nexora_cadastro_local)
                || getResources().getBoolean(R.bool.nexora_celular_usb)) {
            boolean usb = getResources().getBoolean(R.bool.nexora_celular_usb);
            legendaAmbiente = usb ? "Demonstração via USB" : "Ambiente local de teste";
            api = usb ? new NexoraApi(NexoraApi.USB) : new NexoraApi(true);
            cadastro = new CadastroPublico(this, this::login);
        }
        login("");
    }

    private void applyAppearance() {
        setTheme(Ui.darkMode(this) ? R.style.NexoraDarkTheme : R.style.NexoraTheme);
    }

    private void begin() {
        applyAppearance();
        generation++;
        capturaOcorrencia = null;
        saving=false;
        backAction = null;
        root = ui.column();
        root.setBackgroundColor(ui.paper());
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        getWindow().setStatusBarColor(ui.paper());
        getWindow().setNavigationBarColor(ui.surface());
        int systemUi = 0;
        if (!Ui.darkMode(this)) {
            systemUi = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (android.os.Build.VERSION.SDK_INT >= 26) systemUi |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        setContentView(root);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            int lightBars = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            android.view.WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) controller.setSystemBarsAppearance(Ui.darkMode(this) ? 0 : lightBars, lightBars);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(systemUi);
        }
        root.requestApplyInsets();
    }

    private void body() {
        frame = new FrameLayout(this);
        root.addView(frame, new LinearLayout.LayoutParams(-1, 0, 1));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = ui.column();
        content.setPadding(ui.dp(16), ui.dp(20), ui.dp(16), ui.dp(84));
        scroll.addView(content);
        frame.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
    }

    private void login(String notice) {
        token = null;
        account = null;
        begin();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = ui.column();
        page.setBackgroundColor(ui.paper());
        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, -1));
        LinearLayout hero = ui.column();
        hero.setGravity(Gravity.CENTER);
        hero.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Ui.NAVY, Color.rgb(21,62,123)}));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.nexora_logo);
        logo.setContentDescription("NEXORA");
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        hero.addView(logo,new LinearLayout.LayoutParams(ui.dp(160),ui.dp(150)));
        page.addView(hero,new LinearLayout.LayoutParams(-1,ui.dp(210)));
        LinearLayout form = ui.column();
        form.setPadding(ui.dp(22),ui.dp(24),ui.dp(22),ui.dp(20));
        page.addView(form);
        ui.addText(form,"Entrar na conta",22,true);
        ui.space(form,12);
        EditText email = ui.field(form,"E-MAIL",InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        email.setHint("seu@email.com");
        EditText password = ui.passwordField(form, "SENHA");
        password.setHint("Sua senha");

        LinearLayout options = ui.row();
        options.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        TextView forgot = ui.text("Esqueci minha senha",13,Ui.BLUE,false);
        forgot.setPadding(0,ui.dp(10),0,ui.dp(10));
        forgot.setOnClickListener(view -> recuperarSenha(email.getText().toString().trim()));
        options.addView(forgot);
        form.addView(options,new LinearLayout.LayoutParams(-1,-2));
        ui.space(form,10);
        Button submit = ui.button("Entrar",true);
        form.addView(submit,new LinearLayout.LayoutParams(-1,ui.dp(50)));
        TextView feedback = ui.text(notice,13,Ui.MUTED,false);
        int corDoAviso = feedback.getCurrentTextColor();
        feedback.setPadding(0,ui.dp(7),0,ui.dp(7));
        feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        form.addView(feedback);
        LinearLayout pendencia = ui.card(form);
        pendencia.setVisibility(View.GONE);
        ui.divider(form);
        ui.space(form, 10);
        TextView profileCaption = ui.text("Seu perfil é identificado pelo cadastro",13,Ui.MUTED,false);
        profileCaption.setGravity(Gravity.CENTER);
        form.addView(profileCaption,new LinearLayout.LayoutParams(-1,-2));
        ui.space(form, 12);
        CadastroPublico fluxoCadastro = cadastro != null ? cadastro : cadastroOnline;
        Button criarConta = ui.button(fluxoCadastro != null && fluxoCadastro.emAndamento()
            ? "Continuar meu cadastro" : "Ainda não tem conta? Crie a sua agora", false);
        form.addView(criarConta, new LinearLayout.LayoutParams(-1, ui.dp(50)));
        criarConta.setOnClickListener(view -> abrirCadastroDaEntrada(criarConta, feedback));
        TextView contact = ui.text("Proprietário ou gestor? Entre em contato com a Nexora.",13,Ui.BLUE,false);
        contact.setGravity(Gravity.CENTER);
        contact.setPadding(0,ui.dp(12),0,ui.dp(12));
        contact.setOnClickListener(view -> explain("Contato Nexora",
                "O cadastro de proprietários e gestores é feito pela administração.\n\n"
                    + "suporte@nexora.com\n(34) 3234-0000\n\nContatos ilustrativos do projeto acadêmico."));
        form.addView(contact);
        ui.addText(form, legendaAmbiente, 13, false);
        submit.setOnClickListener(view -> {
            pendencia.setVisibility(View.GONE);
            feedback.setTextColor(corDoAviso);
            String address = email.getText().toString().trim();
            String secret = password.getText().toString();
            if(!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches() || secret.isEmpty()) {
                feedback.setText("Informe um e-mail válido e a senha.");
                return;
            }
            submit.setEnabled(false);
            feedback.setText("Entrando…");
            request(session -> {
                String signedIn = api.login(address,secret);
                return new Session(signedIn,api.perfil(signedIn));
            }, session -> {
                password.setText("");
                token = session.token;
                account = session.profile;
                role = account.optString("perfil");
                tab = "inicio";
                dashboard();
            }, feedback, submit, erro -> {
                if (!(erro instanceof NexoraApi.HttpError)) return;
                NexoraApi.HttpError resposta = (NexoraApi.HttpError) erro;
                if (resposta.status != 403 || !resposta.mensagem.startsWith("E-mail não confirmado")) return;
                feedback.setTextColor(ui.redText());
                feedback.setText("E-mail não confirmado. Confirme seu e-mail para acessar o sistema.");
                pendencia.removeAllViews();
                pendencia.setVisibility(View.VISIBLE);
                ui.addText(pendencia, "Não recebeu o link ou digitou o e-mail errado?", 14, true);
                CadastroPublico confirmacao = cadastro != null ? cadastro : cadastroOnline;
                if (confirmacao == null) {
                    cadastroOnline = new CadastroPublico(this, this::login);
                    confirmacao = cadastroOnline;
                }
                CadastroPublico fluxo = confirmacao;
                ui.addButton(pendencia, "Reenviar confirmação", false, () -> fluxo.reenviar(address, feedback));
                ui.addButton(pendencia, "Corrigir e-mail", false, () -> fluxo.corrigir(address));
            });
        });
    }

    private void abrirCadastroDaEntrada(Button botao, TextView aviso) {
        CadastroPublico fluxo = cadastro != null ? cadastro : cadastroOnline;
        if (fluxo != null) {
            fluxo.abrir();
            return;
        }
        botao.setEnabled(false);
        aviso.setText("Verificando disponibilidade do cadastro…");
        request(session -> api.dominiosCadastro(), dominios -> {
            botao.setEnabled(true);
            if (dominios.length() == 0) {
                aviso.setText("O cadastro online ainda não está disponível nesta API.");
                return;
            }
            cadastroOnline = new CadastroPublico(this, this::login);
            cadastroOnline.abrir();
        }, aviso, botao, erro -> {
            if (erro instanceof NexoraApi.HttpError) {
                int status = ((NexoraApi.HttpError) erro).status;
                if (status == 401 || status == 403 || status == 404 || status == 405)
                    aviso.setText("O cadastro online ainda não está disponível nesta API.");
            }
        });
    }

    boolean usaApiDoSite() { return cadastro != null; }

    private void recuperarSenha(String endereco) {
        detail("Recuperar senha", () -> { if (!saving) login(""); });
        ui.addText(content, "Informe o e-mail da sua conta Nexora.", 14, false);
        EditText email = ui.field(content, "E-mail", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        email.setText(endereco);
        TextView retorno = feedback(content);
        retorno.setText("");
        Button enviar = ui.addButton(content, "Solicitar link", true, () -> {});
        enviar.setOnClickListener(view -> {
            String valor = email.getText().toString().trim();
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(valor).matches() || valor.length() > 255) {
                email.setError("Informe um e-mail válido.");
                retorno.setText("Informe um e-mail válido.");
                return;
            }
            if (saving) return;
            email.setError(null);
            saving = true;
            enviar.setEnabled(false);
            retorno.setText("Enviando solicitação…");
            request(ignorado -> api.cadastroAcao("recuperar-senha", new JSONObject().put("email", valor)), resposta -> {
                saving = false;
                email.setEnabled(false);
                enviar.setVisibility(View.GONE);
                retorno.setText("Se a conta puder ser recuperada, você receberá um link por e-mail.");
            }, retorno, enviar);
        });
        ui.addButton(content, "Voltar ao login", false, () -> { if (!saving) login(""); });
    }

    private boolean manages() { return role.equals("GESTOR") || role.equals("ADMINISTRADOR"); }
    private boolean owner() { return role.equals("PROPRIETARIO"); }
    String roleName() {
        if ("INTERESSADO".equals(role) || "COMPRADOR".equals(role)) return "Perfil legado";
        return Access.fromProfile(role).label;
    }

    private void header(String title,Runnable back) {
        LinearLayout bar = ui.row();
        bar.setBackgroundColor(ui.surface());
        bar.setPadding(ui.dp(16),ui.dp(9),ui.dp(16),ui.dp(9));
        if(back!=null) {
            Ui.Icon arrow = new Ui.Icon(this,"back",Ui.NAVY);
            arrow.setBackground(ui.background(ui.softBlue(), 22));
            arrow.setContentDescription("Voltar");
            arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            arrow.setFocusable(true);
            arrow.setOnClickListener(view -> onBackPressed());
            LinearLayout.LayoutParams arrowSize = new LinearLayout.LayoutParams(ui.dp(44), ui.dp(44));
            arrowSize.rightMargin = ui.dp(10);
            bar.addView(arrow, arrowSize);
        }
        bar.addView(ui.text(title,19,Ui.NAVY,true),new LinearLayout.LayoutParams(0,-2,1));
        if(back==null) {
            Ui.Icon guide = new Ui.Icon(this, "guide", Ui.NAVY);
            guide.setContentDescription("Abrir guia do seu perfil");
            guide.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            guide.setFocusable(true);
            guide.setOnClickListener(view -> admin.profileGuide(this::dashboard));
            bar.addView(guide, new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)));
            Ui.Icon bell = new Ui.Icon(this,"bell",Ui.NAVY);
            bell.setContentDescription("Notificações");
            bell.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            bell.setOnClickListener(view -> admin.notifications());
            bar.addView(bell,new LinearLayout.LayoutParams(ui.dp(44),ui.dp(44)));
            String name = account.optString("nome","N");
            TextView avatar = ui.text(name.isEmpty() ? "N" : name.substring(0,1).toUpperCase(Locale.ROOT),14,Color.WHITE,true);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(ui.background(Ui.BLUE,22));
            avatar.setContentDescription("Abrir perfil");
            avatar.setOnClickListener(view -> select("perfil"));
            bar.addView(avatar,new LinearLayout.LayoutParams(ui.dp(36),ui.dp(36)));
        }
        root.addView(bar);
        ui.divider(root);
    }

    private String[][] tabs() {
        switch(role) {
            case "ADMINISTRADOR": return new String[][]{{"inicio","Início","home"},{"usuarios","Usuários","users"},{"auditoria","Auditoria","shield"},{"mais","Mais","more"}};
            case "GESTOR": return new String[][]{{"inicio","Início","home"},{"ocorrencias","Ocorrências","list"},{"imoveis","Imóveis","house"},{"mais","Mais","more"}};
            case "PRESTADOR": return new String[][]{{"inicio","Início","home"},{"kanban","Ordens","list"},{"agenda","Agenda","list"},{"perfil","Perfil","person"}};
            case "PROPRIETARIO": return new String[][]{{"inicio","Início","home"},{"imoveis","Imóveis","house"},{"orcamentos","Orçamentos","list"},{"perfil","Perfil","person"}};
            case "INQUILINO": return new String[][]{{"inicio","Início","home"},{"ocorrencias","Ocorrências","list"},{"imovel","Meu imóvel","house"},{"perfil","Perfil","person"}};
            default: return new String[][]{{"inicio","Início","home"},{"perfil","Perfil","person"}};
        }
    }

    private void nav() {
        ui.divider(root);
        LinearLayout bar = ui.row();
        bar.setPadding(ui.dp(6),ui.dp(4),ui.dp(6),ui.dp(5));
        bar.setBackgroundColor(ui.surface());
        for(String[] item:tabs()) {
            LinearLayout link = ui.column();
            link.setGravity(Gravity.CENTER);
            boolean selected = tab.equals(item[0]);
            int color = selected ? Ui.BLUE : Ui.MUTED;
            FrameLayout iconBox = new FrameLayout(this);
            if (selected) iconBox.setBackground(ui.background(ui.softBlue(), 14));
            iconBox.addView(new Ui.Icon(this,item[2],color),
                    new FrameLayout.LayoutParams(ui.dp(26),ui.dp(26),Gravity.CENTER));
            link.addView(iconBox,new LinearLayout.LayoutParams(ui.dp(48),ui.dp(28)));
            TextView label = ui.text(item[1],11,color,selected);
            label.setGravity(Gravity.CENTER);
            link.addView(label);
            link.setContentDescription(item[1]);
            link.setSelected(selected);
            link.setFocusable(true);
            link.setOnClickListener(view -> select(item[0]));
            link.setMinimumHeight(ui.dp(48));
            bar.addView(link,new LinearLayout.LayoutParams(0,-2,1));
        }
        root.addView(bar);
    }

    void select(String destination) { tab=destination; dashboard(); }

    void dashboard() {
        begin();
        header(role.equals("ADMINISTRADOR") ? "Administração" : "Nexora",null);
        body();
        nav();
        backAction = tab.equals("inicio") ? null : () -> select("inicio");
        switch(tab) {
            case "inicio": home(); break;
            case "ocorrencias": occurrences(); break;
            case "usuarios": users(); break;
            case "auditoria": admin.audit(); break;
            case "imoveis": properties(); break;
            case "imovel": admin.myProperties(); break;
            case "orcamentos": budgets(); break;
            case "mais": more(); break;
            case "kanban":
                if (usaApiDoSite() && "PRESTADOR".equals(role)) {
                    title("Minhas ordens");
                    listOrders(() -> select("kanban"));
                } else {
                    unavailable("Ordens de serviço", "A consulta de ordens pelo prestador ainda está em preparação.", "list");
                }
                break;
            case "agenda":
                if (usaApiDoSite() && "PRESTADOR".equals(role)) providerSchedule();
                else unavailable("Agenda", "Os agendamentos aparecerão aqui quando essa função estiver disponível.", "list");
                break;
            case "perfil": profile(); break;
            default: home();
        }
    }

    void detail(String title,Runnable back) {
        begin(); header(title,back); body(); backAction=back;
    }
    void title(String value) { ui.addText(content,value,21,true); ui.space(content,6); }

    private void home() {
        String name = account.optString("nome","").trim().split("\\s+")[0];
        title("Olá, "+name);
        if(role.equals("ADMINISTRADOR")) {
            admin.home();
        } else if(role.equals("INQUILINO") || manages() || owner()) {
            TextView feedback = feedback(content);
            request(session -> api.listar("/api/v1/ocorrencias",session),list -> {
                feedback.setVisibility(View.GONE);
                counters(list);
                ui.space(content,20);
                ui.addText(content,"Últimas ocorrências",17,true);
                if(list.length()==0) empty(content,"Você ainda não tem ocorrências para acompanhar.");
                for(int i=list.length()-1;i>=Math.max(0,list.length()-3);i--) occurrenceCard(content,list.optJSONObject(i));
                if(owner()) ui.addButton(content,"Consultar orçamento",true,() -> select("orcamentos"));
            },feedback,null);
            occurrenceFab();
        } else if(role.equals("PRESTADOR")) {
            if (usaApiDoSite()) ui.item(content, "Solicitações de orçamento", "Responda aos pedidos da gestão",
                "", "list", this::solicitacoesDoPrestador);
            ui.item(content,"Minhas ordens","Acompanhe os serviços","","list",() -> select("kanban"));
            ui.item(content,"Agenda","Organize seus atendimentos","","list",() -> select("agenda"));
            ui.addButton(content,"Tipos de serviço",false,this::services);
        } else {
            ui.info(content,"Acesso ao Nexora","Consulte seu perfil ou solicite à imobiliária um perfil de locação ou manutenção.","person");
        }
    }

    private void vinculosPendentes(JSONObject propriedade, String aviso) {
        detail("Vínculos do imóvel", () -> propertyDetail(propriedade));
        title(value(propriedade, "identificacao"));
        String rota = "/api/v1/imoveis/" + propriedade.optLong("id") + "/vinculos";
        if (!aviso.isEmpty()) ui.addText(content, aviso, 14, true);
        TextView mensagem = feedback(content);
        Button atualizar = ui.addButton(content, "Atualizar lista", false, () -> vinculosPendentes(propriedade, ""));
        atualizar.setEnabled(false);
        request(sessao -> api.listar(rota, sessao), lista -> {
            atualizar.setEnabled(true);
            mensagem.setVisibility(View.GONE);
            boolean encontrouPendente = false;
            for (int i = 0; i < lista.length(); i++) {
                JSONObject pedido = lista.optJSONObject(i);
                if (pedido == null || !"PENDENTE".equals(pedido.optString("status"))) continue;
                encontrouPendente = true;
                LinearLayout card = ui.card(content);
                String nome = value(pedido, "nome");
                String imovel = value(propriedade, "identificacao");
                ui.addText(card, nome, 16, true);
                ui.addText(card, "Solicitação de " + value(pedido, "papel").toLowerCase(Locale.ROOT), 14, false);
                ui.addText(card, "Aguardando aprovação", 13, false);
                TextView retorno = feedback(card);
                retorno.setText("");
                Button aprovar = ui.button("Aprovar vínculo", true);
                card.addView(aprovar);
                aprovar.setOnClickListener(view -> new AlertDialog.Builder(this)
                    .setTitle("Aprovar vínculo")
                    .setMessage("Autorizar " + nome + " a acessar " + imovel + "?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Aprovar", (dialog, qual) -> {
                        long id = pedido.optLong("id");
                        mutate(aprovar, retorno, rota + "/" + id + "/aprovar",
                            "POST", null, () -> vinculosPendentes(propriedade, "Vínculo aprovado."));
                    })
                    .show());
            }
            if (!encontrouPendente) empty(content, "Nenhuma solicitação de vínculo aguardando sua aprovação.");
            boolean temHistorico = false;
            for (int i = 0; i < lista.length(); i++) {
                JSONObject vinculo = lista.optJSONObject(i);
                if (vinculo == null) continue;
                String situacao = vinculo.optString("status");
                String rotulo;
                switch (situacao) {
                    case "ATIVO": rotulo = "Ativo"; break;
                    case "ENCERRADO":
                    case "INATIVO": rotulo = "Inativo · vínculo encerrado"; break;
                    case "RECUSADO": rotulo = "Recusado"; break;
                    default: continue;
                }
                if (!temHistorico) ui.addText(content, "Vínculos e histórico", 17, true);
                temHistorico = true;
                LinearLayout card = ui.card(content);
                ui.addText(card, value(vinculo, "nome"), 16, true);
                ui.addText(card, status(value(vinculo, "papel")), 14, false);
                card.addView(ui.statusBadge(rotulo));
                if (!vinculo.isNull("dataFim"))
                    ui.addText(card, "Encerrado em " + date(value(vinculo, "dataFim")), 13, false);
                if (!vinculo.isNull("motivoEncerramento"))
                    ui.addText(card, "Motivo: " + vinculo.optString("motivoEncerramento"), 14, false);
                if ("ATIVO".equals(situacao) && vinculo.optLong("id") > 0) {
                    ui.addButton(card, "Encerrar vínculo", false,
                        () -> encerrarVinculoComMotivo(propriedade, rota, vinculo));
                }
            }
        }, mensagem, atualizar);
    }

    private void encerrarVinculoComMotivo(JSONObject imovel, String rota, JSONObject vinculo) {
        LinearLayout formulario = ui.column();
        formulario.setPadding(ui.dp(24), ui.dp(8), ui.dp(24), 0);
        EditText motivo = ui.field(formulario, "Motivo do encerramento", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        motivo.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(300)});
        TextView mensagem = feedback(formulario);
        mensagem.setText("");
        AlertDialog dialogo = new AlertDialog.Builder(this).setTitle("Encerrar vínculo?")
            .setMessage(value(vinculo, "nome") + " · " + value(imovel, "identificacao"))
            .setView(formulario).setNegativeButton("Voltar", null)
            .setPositiveButton("Encerrar", null).create();
        dialogo.show();
        Button encerrar = dialogo.getButton(AlertDialog.BUTTON_POSITIVE);
        encerrar.setOnClickListener(view -> {
            JSONObject body = new JSONObject();
            try {
                body.put("motivo", required(motivo));
            } catch (IllegalArgumentException | org.json.JSONException erro) {
                motivo.setError("Informe o motivo do encerramento.");
                return;
            }
            mutate(encerrar, mensagem, rota + "/" + vinculo.optLong("id") + "/encerrar", "POST", body, () -> {
                dialogo.dismiss();
                vinculosPendentes(imovel, "Vínculo encerrado. O motivo foi salvo no histórico.");
            });
        });
    }

    private void counters(JSONArray list) {
        int open=0,running=0,done=0;
        for(int i=0;i<list.length();i++) {
            String state=statusGroup(value(list.optJSONObject(i),"status"));
            if(state.equals("CONCLUIDA") || state.equals("ENCERRADA")) done++;
            else if(state.equals("EM_EXECUCAO")) running++;
            else if(state.equals("ABERTA")) open++;
        }
        LinearLayout row=ui.row();
        String[] values={String.valueOf(open),String.valueOf(running),String.valueOf(done)};
        String[] labels={"Abertas","Em execução","Concluídas"};
        int[] colors={Ui.BLUE,ui.orangeText(),ui.greenText()};
        int[] backgrounds={ui.softBlue(),ui.softOrange(),ui.softGreen()};
        for(int i=0;i<3;i++) {
            LinearLayout box=ui.column();
            box.setPadding(ui.dp(10),ui.dp(12),ui.dp(6),ui.dp(12));
            box.setBackground(ui.background(backgrounds[i],12));
            box.addView(ui.text(values[i],23,colors[i],true));
            box.addView(ui.text(labels[i],11,Ui.NAVY,false));
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,-2,1);
            size.setMargins(ui.dp(2),0,ui.dp(2),0);
            row.addView(box,size);
        }
        content.addView(row);
    }

    void occurrences() {
        title("Ocorrências");
        TextView feedback=feedback(content);
        request(session -> api.listar("/api/v1/ocorrencias",session),list -> {
            feedback.setVisibility(View.GONE);
            filterList(content,list,true,this::occurrenceCard);
        },feedback,null);
        occurrenceFab();
    }

    void propertyOccurrenceHistory(long propertyId, String propertyName, Runnable back) {
        detail("Histórico de ocorrências", back);
        title(propertyName);
        TextView message = feedback(content);
        message.setText("Carregando ocorrências do imóvel…");
        request(session -> api.listar("/api/v1/ocorrencias", session), list -> {
            message.setVisibility(View.GONE);
            JSONArray history = new JSONArray();
            for (int i = 0; i < list.length(); i++) {
                JSONObject item = list.optJSONObject(i);
                if (item != null && item.optLong("imovelId") == propertyId) history.put(item);
            }
            if (history.length() == 0) {
                empty(content, "Nenhuma ocorrência disponível para este imóvel.");
                return;
            }
            filterList(content, history, true, (parent, item) -> occurrenceCard(parent, item,
                    () -> propertyOccurrenceHistory(propertyId, propertyName, back)));
        }, message, null);
    }

    private void occurrenceFab() {
        if(!role.equals("INQUILINO") && !owner())return;
        Ui.Icon plus=new Ui.Icon(this,"plus",Color.WHITE);
        plus.setBackground(ui.background(Ui.ORANGE,30));
        plus.setElevation(ui.dp(5));
        plus.setContentDescription("Nova ocorrência");
        plus.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        plus.setOnClickListener(view -> occurrenceForm());
        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(ui.dp(56),ui.dp(56),Gravity.BOTTOM|Gravity.END);
        pos.setMargins(0,0,ui.dp(18),ui.dp(16));
        frame.addView(plus,pos);
    }

    void filterList(LinearLayout parent,JSONArray data,boolean statuses,RenderItem renderer) {
        final String[] selected={""};
        LinearLayout choices=ui.row();
        if(statuses) {
            HorizontalScrollView filters=new HorizontalScrollView(this);
            filters.setHorizontalScrollBarEnabled(false);
            filters.addView(choices);
            parent.addView(filters);
        }
        EditText search=ui.field(parent,statuses ? "Buscar ocorrências" : "Buscar",InputType.TYPE_CLASS_TEXT);
        LinearLayout results=ui.column();
        parent.addView(results);
        Runnable render=() -> {
            results.removeAllViews();
            String query=search.getText().toString().trim().toLowerCase(Locale.ROOT);
            int matched=0;
            for(int i=0;i<data.length();i++) {
                JSONObject item=data.optJSONObject(i);
                if(item==null)continue;
                if(!selected[0].isEmpty() && !statusGroup(value(item,"status")).equals(selected[0]))continue;
                if(!item.toString().toLowerCase(Locale.ROOT).contains(query))continue;
                renderer.draw(results,item);
                matched++;
            }
            if(matched==0)empty(results,"Nenhum registro encontrado.");
        };
        if(statuses) {
            String[] labels={"Todas","Abertas","Em execução","Concluídas","Encerradas","Pausadas","Canceladas"};
            String[] states={"","ABERTA","EM_EXECUCAO","CONCLUIDA","ENCERRADA","PAUSADA","CANCELADA"};
            for(int i=0;i<labels.length;i++) {
                final String state=states[i];
                TextView choice=ui.text(labels[i],12,i==0?Color.WHITE:Ui.BLUE,true);
                choice.setPadding(ui.dp(11),ui.dp(10),ui.dp(11),ui.dp(10));
                choice.setBackground(ui.outlined(i==0?ui.primaryFill():ui.surface(),18));
                LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-2,-2);
                size.setMargins(0,0,ui.dp(5),ui.dp(12));
                choices.addView(choice,size);
                choice.setOnClickListener(view -> {
                    selected[0]=state;
                    for(int j=0;j<choices.getChildCount();j++) {
                        TextView sibling=(TextView)choices.getChildAt(j);
                        boolean active=sibling==choice;
                        sibling.setTextColor(active?Color.WHITE:ui.textColor(Ui.BLUE));
                        sibling.setBackground(ui.outlined(active?ui.primaryFill():ui.surface(),18));
                    }
                    render.run();
                });
            }
        }
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {render.run();}
            public void afterTextChanged(Editable editable) {}
        });
        render.run();
    }

    private String statusGroup(String state) {
        String normalized = state.toUpperCase(Locale.ROOT);
        return normalized.equals("CONCLUIDO") ? "CONCLUIDA" : normalized;
    }

    private void occurrenceCard(LinearLayout parent,JSONObject item) {
        occurrenceCard(parent, item, this::dashboard);
    }

    private void occurrenceCard(LinearLayout parent, JSONObject item, Runnable back) {
        if(item==null)return;
        String description = value(item, "descricao");
        String summary = value(item, "categoria") + " · Nº " + value(item, "id");
        String state = statusGroup(value(item, "status"));
        String stateLabel = status(state);
        LinearLayout card = ui.card(parent);
        LinearLayout row = ui.row();
        Ui.Icon symbol = new Ui.Icon(this, "list", Ui.MUTED);
        symbol.setBackground(ui.background(ui.softBlue(), 12));
        row.addView(symbol, new LinearLayout.LayoutParams(ui.dp(46), ui.dp(46)));
        LinearLayout details = ui.column();
        LinearLayout.LayoutParams detailsSize = new LinearLayout.LayoutParams(0, -2, 1);
        detailsSize.leftMargin = ui.dp(12);
        row.addView(details, detailsSize);
        details.addView(ui.text(description, 15, Ui.NAVY, true));
        ui.space(details, 4);
        details.addView(ui.text(summary, 12, Ui.MUTED, false));
        ui.space(details, 6);
        details.addView(ui.statusBadge(stateLabel), new LinearLayout.LayoutParams(-2, -2));
        card.addView(row);
        card.setContentDescription(description + ". " + summary + ". " + stateLabel);
        card.setFocusable(true);
        card.setOnClickListener(view -> occurrenceDetail(item, back));
    }

    void occurrenceDetail(JSONObject item) {
        occurrenceDetail(item, this::dashboard);
    }

    private void occurrenceDetail(JSONObject item, Runnable back) {
        detail("Detalhe da ocorrência", back);
        LinearLayout hero=ui.card(content);
        hero.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Ui.NAVY,Ui.BLUE}));
        hero.addView(ui.text(status(value(item,"status")),12,Color.WHITE,true));
        hero.addView(ui.text(value(item,"descricao"),22,Color.WHITE,true));
        String imovel = item.optString("imovelIdentificacao", "");
        hero.addView(ui.text(imovel.isEmpty() ? "Imóvel nº " + value(item, "imovelId") : imovel, 13, Color.WHITE, false));
        LinearLayout data=ui.card(content);
        ui.addText(data,"Informações da ocorrência",17,true);
        ui.addText(data,"Categoria: "+value(item,"categoria"),14,false);
        if (!item.isNull("autorNome")) ui.addText(data, "Aberta por: " + item.optString("autorNome"), 14, false);
        if (!item.isNull("prioridade")) ui.addText(data, "Prioridade: " + status(item.optString("prioridade")), 14, false);
        if (!item.isNull("criadaEm")) ui.addText(data, "Abertura: " + date(item.optString("criadaEm")), 14, false);
        ui.info(content,"Acompanhamento","Situação atual: "+status(value(item,"status"))+".","list");
        if (item.optLong("id") > 0) {
            ui.addButton(content, "Ver fotos da ocorrência", false,
                () -> EvidenciasOcorrencia.mostrar(this, item.optLong("id"), () -> occurrenceDetail(item, back)));
        }
        String currentStatus = item.optString("status");
        if (usaApiDoSite()) {
            String custo = custoReparoLabel(item.optString("responsavelPagamento"));
            if (!custo.isEmpty()) ui.addText(data, "Custo do reparo a cargo de: " + custo, 14, false);
            String parecer = item.isNull("parecerGestao") ? "" : item.optString("parecerGestao");
            if (!parecer.isEmpty()) ui.addText(data, "Parecer: " + parecer, 14, false);
            if (manages() && ("ABERTA".equals(currentStatus) || "EM_ANALISE".equals(currentStatus))) {
                ui.addButton(content, "Aprovar ocorrência", true, () -> analisarOcorrencia(item, true, back));
                ui.addButton(content, "Reprovar ocorrência", false, () -> analisarOcorrencia(item, false, back));
            }
            if (manages() && java.util.Arrays.asList("ABERTA", "EM_ANALISE", "PAUSADA").contains(currentStatus))
                acoesOcorrenciaLocal(item, back);
            if (manages() && java.util.Arrays.asList("APROVADA", "EM_ORCAMENTO").contains(currentStatus))
                ui.addButton(content, "Solicitar orçamento", true, () -> solicitarOrcamento(item, back));
        }
        if (!usaApiDoSite()) admin.occurrenceActions(item);
        if (manages() && "CONCLUIDA".equals(currentStatus)) {
            TextView feedback = feedback(content);
            Button close = ui.button("Encerrar ocorrência", true);
            content.addView(close, new LinearLayout.LayoutParams(-1, ui.dp(50)));
            close.setOnClickListener(view -> {
                JSONObject body = new JSONObject();
                try {
                    body.put("status", "ENCERRADA");
                } catch (org.json.JSONException error) {
                    feedback.setText("Não foi possível preparar o encerramento.");
                    return;
                }
                mutate(close, feedback, "/api/v1/ocorrencias/" + value(item, "id") + "/status",
                        "PATCH", body, () -> select("ocorrencias"));
            });
        } else if (!usaApiDoSite() && manages() && !java.util.Arrays.asList("PAUSADA","CANCELADA","ENCERRADA").contains(currentStatus)) {
            Spinner state=spinner(content,"Alterar situação",new String[]{"ABERTA","EM_ANALISE","EM_ORCAMENTO",
                    "APROVADA","EM_EXECUCAO","CONCLUIDA"});
            for (int index = 0; index < state.getCount(); index++) {
                if (state.getItemAtPosition(index).equals(value(item, "status"))) state.setSelection(index);
            }
            TextView feedback=feedback(content);feedback.setText("");
            Button save=ui.button("Atualizar situação",true);
            content.addView(save,new LinearLayout.LayoutParams(-1,ui.dp(50)));
            save.setOnClickListener(view -> {
                JSONObject body=new JSONObject();
                try{body.put("status",state.getSelectedItem().toString());}
                catch(Exception error){feedback.setText("Confira a situação selecionada.");return;}
                mutate(save,feedback,"/api/v1/ocorrencias/"+value(item,"id")+"/status","PATCH",body,() -> select("ocorrencias"));
            });
        }
    }

    private String custoReparoLabel(String responsavel) {
        switch (responsavel) {
            case "PROPRIETARIO": return "Proprietário";
            case "INQUILINO": return "Inquilino";
            case "IMOBILIARIA": return "Imobiliária";
            default: return "";
        }
    }

    private void acoesOcorrenciaLocal(JSONObject item, Runnable back) {
        ui.addButton(content, "Editar ocorrência", false, () -> editarOcorrenciaLocal(item, back));
        boolean pausada = "PAUSADA".equals(item.optString("status"));
        String acao = pausada ? "Retomar ocorrência" : "Pausar ocorrência";
        TextView mensagem = feedback(content);
        mensagem.setText("");
        ui.addButton(content, acao, false, () -> mudarSituacaoLocal(item, pausada ? "EM_ANALISE" : "PAUSADA", mensagem, back));
        ui.addButton(content, "Cancelar ocorrência", false, () ->
            new AlertDialog.Builder(this).setTitle("Cancelar ocorrência?")
                .setMessage("O registro permanece disponível no histórico.")
                .setNegativeButton("Voltar", null)
                .setPositiveButton("Confirmar", (dialog, which) ->
                    mudarSituacaoLocal(item, "CANCELADA", mensagem, back)).show());
    }

    private void mudarSituacaoLocal(JSONObject item, String situacao, TextView mensagem, Runnable back) {
        JSONObject body = new JSONObject();
        try {
            body.put("status", situacao);
        } catch (org.json.JSONException error) {
            mensagem.setText("Não foi possível preparar a mudança de situação.");
            return;
        }
        mutate(null, mensagem, "/api/v1/ocorrencias/" + item.optLong("id") + "/status", "PATCH", body, back);
    }

    private void editarOcorrenciaLocal(JSONObject item, Runnable back) {
        detail("Editar ocorrência", () -> occurrenceDetail(item, back));
        EditText descricao = ui.field(content, "Descrição", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        descricao.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(2000)});
        descricao.setText(item.optString("descricao"));
        TextView mensagem = feedback(content);
        request(session -> api.categoriasCadastro(), catalogo -> {
            java.util.List<JSONObject> categorias = new java.util.ArrayList<>();
            java.util.List<String> nomes = new java.util.ArrayList<>();
            nomes.add("Selecione a categoria");
            int selecionada = 0;
            for (int i = 0; i < catalogo.length(); i++) {
                JSONObject categoria = catalogo.optJSONObject(i);
                if (categoria == null || !categoria.optBoolean("ativo")) continue;
                categorias.add(categoria);
                nomes.add(categoria.optString("nome"));
                if (categoria.optLong("id") == item.optLong("tipoServicoId")) selecionada = categorias.size();
            }
            mensagem.setText("");
            Spinner categoria = spinner(content, "Categoria", nomes.toArray(new String[0]));
            categoria.setSelection(selecionada);
            Button salvar = ui.addButton(content, "Salvar ocorrência", true, () -> {});
            salvar.setOnClickListener(view -> {
                int escolha = categoria.getSelectedItemPosition();
                String texto = descricao.getText().toString().trim();
                if (escolha < 1 || texto.isEmpty()) {
                    mensagem.setText("Informe a descrição e a categoria.");
                    return;
                }
                JSONObject body = new JSONObject();
                try {
                    body.put("descricao", texto);
                    body.put("tipoServicoId", categorias.get(escolha - 1).optLong("id"));
                } catch (org.json.JSONException error) {
                    mensagem.setText("Não foi possível preparar a edição.");
                    return;
                }
                mutate(salvar, mensagem, "/api/v1/ocorrencias/" + item.optLong("id"), "PUT", body, back);
            });
        }, mensagem, null);
    }

    private void analisarOcorrencia(JSONObject item, boolean aprovada, Runnable back) {
        String acao = aprovada ? "Aprovar ocorrência" : "Reprovar ocorrência";
        detail(acao, () -> occurrenceDetail(item, back));
        String[] responsaveis = {"", "PROPRIETARIO", "INQUILINO", "IMOBILIARIA"};
        Spinner custo = aprovada ? spinner(content, "Quem arca com o custo do reparo?", new String[]{
            "Selecione", custoReparoLabel(responsaveis[1]), custoReparoLabel(responsaveis[2]),
            custoReparoLabel(responsaveis[3])
        }) : null;
        EditText parecer = ui.field(content, "Parecer (opcional)",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        parecer.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1000)});
        TextView feedback = feedback(content);
        Button confirmar = ui.addButton(content, "Confirmar decisão", true, () -> {});
        confirmar.setOnClickListener(view -> {
            int escolhido = custo == null ? 0 : custo.getSelectedItemPosition();
            if (aprovada && escolhido <= 0) {
                feedback.setText("Selecione quem arca com o custo do reparo.");
                return;
            }
            JSONObject body = new JSONObject();
            try {
                body.put("aprovada", aprovada);
                if (aprovada) body.put("responsavelPagamento", responsaveis[escolhido]);
                String texto = parecer.getText().toString().trim();
                if (!texto.isEmpty()) body.put("parecer", texto);
            } catch (org.json.JSONException error) {
                feedback.setText("Não foi possível preparar a análise.");
                return;
            }
            mutate(confirmar, feedback, "/api/v1/ocorrencias/" + item.optLong("id") + "/analise",
                "POST", body, back);
        });
    }

    private void occurrenceForm() {
        EvidenciasOcorrencia nova = new EvidenciasOcorrencia(this);
        nova.formulario();
        capturaOcorrencia = nova;
    }

    private void users() {
        admin.users();
    }

    void cadastroAdministrativo(boolean gestor) {
        if (!"ADMINISTRADOR".equals(role) || !usaApiDoSite()) return;
        String acao = gestor ? "Cadastrar gestor" : "Cadastrar proprietário";
        detail(gestor ? "Gestor e imobiliária" : "Novo proprietário", this::users);
        EditText nome = ui.campoNome(content, gestor ? "Nome da imobiliária" : "Nome completo ou razão social");
        EditText email = ui.field(content, "E-mail", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        Spinner tipo = gestor ? null : spinner(content, "Tipo de documento", new String[]{"CPF", "CNPJ"});
        EditText documento = ui.field(content, gestor ? "CNPJ da imobiliária" : "Número do CPF ou CNPJ", InputType.TYPE_CLASS_TEXT);
        EditText telefone = ui.field(content, "Telefone com DDD", InputType.TYPE_CLASS_PHONE);
        EditText senha = ui.passwordField(content, "Senha inicial");
        showPasswordRequirements(senha);
        TextView mensagem = feedback(content);
        mensagem.setText("");
        Button salvar = ui.addButton(content, acao, true, () -> {});
        salvar.setOnClickListener(view -> {
            JSONObject dados = new JSONObject();
            try {
                dados.put(gestor ? "nomeImobiliaria" : "nome", required(nome));
                dados.put("email", required(email));
                dados.put(gestor || tipo.getSelectedItemPosition() == 1 ? "cnpj" : "cpf", required(documento));
                dados.put("telefone", required(telefone));
                if (senha.length() == 0) throw new IllegalArgumentException();
                dados.put("senha", senha.getText().toString());
            } catch (IllegalArgumentException | org.json.JSONException erro) {
                mensagem.setText("Preencha os dados de cadastro e a senha inicial.");
                return;
            }
            mutate(salvar, mensagem, gestor ? "/api/v1/usuarios/gestores" : "/api/v1/usuarios/proprietarios",
                "POST", dados, () -> {
                    users();
                    if (!gestor) android.widget.Toast.makeText(this,
                        "Cadastro criado. Oriente o proprietário a confirmar o e-mail.", android.widget.Toast.LENGTH_LONG).show();
                });
        });
    }

    void userForm() {
        if (!"ADMINISTRADOR".equals(role)) return;
        detail("Novo usuário",this::users);
        EditText name=ui.campoNome(content, "Nome");
        EditText email=ui.field(content,"E-mail",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText password = ui.passwordField(content, "Senha inicial");
        showPasswordRequirements(password);
        String[] roles={"INQUILINO","PROPRIETARIO","PRESTADOR","GESTOR","ADMINISTRADOR"};
        Spinner profile=spinner(content,"Perfil",new String[]{"Inquilino","Proprietário","Prestador","Gestor","Administrador"});
        LinearLayout documents = ui.column();
        documents.setVisibility(View.GONE);
        content.addView(documents);
        LinearLayout typeSelector = ui.column();
        documents.addView(typeSelector);
        Spinner type = spinner(typeSelector, "Tipo de pessoa", new String[]{"Pessoa física", "Pessoa jurídica"});
        int captionPosition = documents.getChildCount();
        EditText document = ui.field(documents, "CPF", InputType.TYPE_CLASS_NUMBER);
        TextView documentCaption = (TextView)documents.getChildAt(captionPosition);
        String[] documentType = {"PF"};
        AdapterView.OnItemSelectedListener updateDocument = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int selected = profile.getSelectedItemPosition();
                boolean cpfOnly = selected == 0 || selected == 3;
                typeSelector.setVisibility(cpfOnly ? View.GONE : View.VISIBLE);
                if (cpfOnly && type.getSelectedItemPosition() != 0) type.setSelection(0);
                String current = !cpfOnly && type.getSelectedItemPosition() == 1 ? "PJ" : "PF";
                if (!current.equals(documentType[0])) document.setText("");
                documentType[0] = current;
                String label = "PJ".equals(current) ? "CNPJ" : "CPF";
                documentCaption.setText(label);
                document.setContentDescription(label);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };
        profile.setOnItemSelectedListener(updateDocument);
        type.setOnItemSelectedListener(updateDocument);
        boolean[] supportsDocuments = {false};
        TextView feedback=feedback(content);feedback.setText("Consultando os campos disponíveis para o cadastro…");
        Button save=ui.button("Cadastrar usuário",true);
        content.addView(save,new LinearLayout.LayoutParams(-1,ui.dp(50)));
        save.setEnabled(false);
        request(session -> api.listar("/api/v1/usuarios", session), users -> {
            for (int i = 0; i < users.length(); i++) {
                JSONObject user = users.optJSONObject(i);
                if (user != null && user.has("tipoPessoa") && user.has("documentoMascarado")) {
                    supportsDocuments[0] = true;
                    break;
                }
            }
            documents.setVisibility(supportsDocuments[0] ? View.VISIBLE : View.GONE);
            feedback.setText(supportsDocuments[0] ? "" : "Este ambiente ainda não aceita CPF ou CNPJ neste cadastro.");
            save.setEnabled(true);
        }, feedback, null);
        save.setOnClickListener(view -> {
            String initialPassword = password.getText().toString();
            for (boolean met : passwordRequirements(initialPassword)) {
                if (!met) {
                    feedback.setText("A senha inicial precisa atender a todos os requisitos.");
                    password.requestFocus();
                    return;
                }
            }
            try{
                JSONObject body=new JSONObject();
                String address=required(email);
                if(!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches())throw new IllegalArgumentException();
                body.put("nome",required(name));body.put("email",address);body.put("senha",initialPassword);
                body.put("perfil",roles[profile.getSelectedItemPosition()]);
                if (supportsDocuments[0]) {
                    boolean pj = "PJ".equals(documentType[0]);
                    String digits = document.getText().toString().trim().replaceAll("[./-]", "");
                    if (!digits.matches(pj ? "[0-9]{14}" : "[0-9]{11}")) {
                        feedback.setText(pj ? "Informe um CNPJ com 14 dígitos." : "Informe um CPF com 11 dígitos.");
                        return;
                    }
                    body.put("tipoPessoa", documentType[0]);
                    body.put("documento", digits);
                }
                new AlertDialog.Builder(this).setTitle("Confirmar perfil")
                        .setMessage("Cadastrar "+required(name)+" como "+profile.getSelectedItem()+"?")
                        .setNegativeButton("Voltar",null).setPositiveButton("Cadastrar",(dialog,which) ->
                                mutate(save,feedback,"/api/v1/usuarios","POST",body,() -> {
                                    password.setText("");
                                    document.setText("");
                                    select("usuarios");
                                })).show();
            }catch(Exception error){feedback.setText("Preencha nome, e-mail válido e senha.");}
        });
    }

    private static final java.util.regex.Pattern SPECIAL_PASSWORD_CHARACTER =
            java.util.regex.Pattern.compile("[\\p{P}\\p{S}]");

    static boolean[] passwordRequirements(String password) {
        return new boolean[]{
                password.codePointCount(0, password.length()) >= 8,
                password.codePoints().anyMatch(Character::isUpperCase),
                password.codePoints().anyMatch(Character::isLowerCase),
                password.codePoints().anyMatch(Character::isDigit),
                SPECIAL_PASSWORD_CHARACTER.matcher(password).find()
        };
    }

    void showPasswordRequirements(EditText field) {
        ui.addText(content, "Requisitos da senha", 14, true);
        String[] labels = {"Pelo menos 8 caracteres", "Uma letra maiúscula", "Uma letra minúscula",
                "Um número", "Um caractere especial"};
        TextView[] indicators = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            indicators[i] = ui.text("", 13, Ui.MUTED, false);
            content.addView(indicators[i]);
        }
        ui.space(content, 14);
        Runnable render = () -> {
            boolean[] met = passwordRequirements(field.getText().toString());
            for (int i = 0; i < labels.length; i++) {
                indicators[i].setText((met[i] ? "Atendido — " : "Pendente — ") + labels[i]);
                indicators[i].setTextColor(met[i] ? ui.greenText() : ui.textColor(Ui.MUTED));
            }
        };
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { render.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        render.run();
    }

    private void properties() {
        if(!manages() && !(cadastro != null && owner())) {
            admin.myProperties();
            return;
        }
        title("Imóveis");
        if (manages() || (usaApiDoSite() && owner())) ui.addButton(content,"Novo imóvel",true,() -> propertyForm(null));
        simpleList("/api/v1/imoveis",(parent,item) -> ui.item(parent,value(item,"identificacao"),
                "Imóvel nº "+value(item,"id"),"","house",() -> propertyDetail(item)));
    }

    private void propertyDetail(JSONObject item) {
        detail("Detalhe do imóvel", () -> select("imoveis"));
        LinearLayout card = ui.card(content);
        ui.addText(card, value(item, "identificacao"), 22, true);
        if (usaApiDoSite()) {
            JSONObject endereco = item.optJSONObject("endereco");
            if (!item.isNull("codigo")) ui.addText(card, "Código do imóvel: " + item.optString("codigo"), 14, false);
            if (endereco != null) {
                ui.addText(card, value(endereco, "logradouro") + ", " + value(endereco, "numero"), 14, false);
                ui.addText(card, value(endereco, "cidade") + " · " + value(endereco, "estado"), 14, false);
            }
        } else {
            ui.addText(card, "Endereço nº " + value(item, "enderecoId"), 14, false);
        }
        if (manages() || (usaApiDoSite() && owner())) ui.addButton(content, "Editar imóvel", false, () -> propertyForm(item));
        if (cadastro != null && (manages() || owner())) {
            ui.addButton(content, "Vínculos do imóvel", false, () -> vinculosPendentes(item, ""));
        }
        long imovelId = item.optLong("id");
        if (usaApiDoSite() && owner() && imovelId > 0) {
            ui.addButton(content, "Ver histórico de ocorrências", false,
                () -> propertyOccurrenceHistory(imovelId, value(item, "identificacao"), () -> propertyDetail(item)));
        }
    }

    private void imobiliariaDoImovel(JSONObject imovel, String aviso) {
        detail("Imobiliária responsável", () -> propertyDetail(imovel));
        title(value(imovel, "identificacao"));
        if (!aviso.isEmpty()) ui.addText(content, aviso, 14, true);
        String path = "/api/v1/imoveis/" + imovel.optLong("id") + "/imobiliaria";
        TextView mensagem = feedback(content);
        Button atualizar = ui.addButton(content, "Atualizar imobiliárias", false, () -> imobiliariaDoImovel(imovel, ""));
        atualizar.setEnabled(false);
        request(sessao -> api.consultar(path, sessao), configuracao -> {
            atualizar.setEnabled(true);
            mensagem.setVisibility(View.GONE);
            JSONObject atual = configuracao.optJSONObject("atual");
            long atualId = atual == null ? -1 : atual.optLong("id");
            ui.addText(content, atual == null ? "Imóvel sem imobiliária atribuída"
                : "Responsável atual: " + value(atual, "nome"), 16, true);
            JSONArray empresas = configuracao.optJSONArray("disponiveis");
            java.util.List<JSONObject> opcoes = new java.util.ArrayList<>();
            opcoes.add(null);
            if (empresas != null) for (int i = 0; i < empresas.length(); i++) {
                JSONObject empresa = empresas.optJSONObject(i);
                if (empresa != null && empresa.optLong("id") > 0 && empresa.optLong("id") != atualId) opcoes.add(empresa);
            }
            if (opcoes.size() == 1) {
                ui.addText(content, "Nenhuma outra imobiliária ativa está disponível.", 14, false);
                return;
            }
            String[] nomes = new String[opcoes.size()];
            nomes[0] = "Selecione uma imobiliária";
            for (int i = 1; i < nomes.length; i++) nomes[i] = value(opcoes.get(i), "nome");
            Spinner seletor = spinner(content, "Nova imobiliária responsável", nomes);
            TextView retorno = feedback(content);
            retorno.setText("");
            Button salvar = ui.addButton(content, "Salvar imobiliária", true, () -> {});
            salvar.setOnClickListener(view -> {
                int escolha = seletor.getSelectedItemPosition();
                if (escolha <= 0) {
                    retorno.setText("Selecione uma imobiliária.");
                    return;
                }
                JSONObject empresa = opcoes.get(escolha);
                new AlertDialog.Builder(this)
                    .setTitle("Confirmar imobiliária")
                    .setMessage("Atribuir " + value(empresa, "nome") + " como responsável por este imóvel?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Confirmar", (dialog, qual) -> {
                        try {
                            JSONObject dados = new JSONObject().put("empresaId", empresa.optLong("id"));
                            mutate(salvar, retorno, path, "PUT", dados,
                                () -> imobiliariaDoImovel(imovel, "Imobiliária responsável atualizada."));
                        } catch (org.json.JSONException erro) {
                            retorno.setText("Não foi possível preparar a atribuição.");
                        }
                    }).show();
            });
        }, mensagem, atualizar);
    }

    private void propertyForm(JSONObject item) {
        if (usaApiDoSite() && (manages() || owner())) {
            formularioImovelIntegrado(item);
            return;
        }
        if (!manages()) return;
        detail(item == null ? "Novo imóvel" : "Editar imóvel", item == null ? () -> select("imoveis") : () -> propertyDetail(item));
        EditText identification = ui.field(content, "Identificação", InputType.TYPE_CLASS_TEXT);
        TextView feedback = feedback(content);
        Button save = ui.addButton(content, "Salvar imóvel", true, () -> {});
        if (item != null) {
            identification.setText(value(item, "identificacao"));
            save.setOnClickListener(view -> saveProperty(item, identification, item.optLong("enderecoId"), save, feedback));
            return;
        }
        save.setEnabled(false);
        request(session -> api.listar("/api/v1/enderecos", session), addresses -> {
            if (addresses.length() == 0) {
                feedback.setText("Cadastre um endereço antes de criar o imóvel.");
                return;
            }
            String[] labels = new String[addresses.length()];
            for (int i = 0; i < labels.length; i++) {
                JSONObject address = addresses.optJSONObject(i);
                labels[i] = value(address, "logradouro") + ", " + value(address, "numero")
                        + " — " + value(address, "cidade");
            }
            Spinner address = spinner(content, "Endereço cadastrado", labels);
            save.setOnClickListener(view -> {
                int selected = address.getSelectedItemPosition();
                if (selected >= 0) saveProperty(null, identification, addresses.optJSONObject(selected).optLong("id"), save, feedback);
            });
            feedback.setText("");
            save.setEnabled(true);
        }, feedback, null);
    }

    private void formularioImovelIntegrado(JSONObject item) {
        detail(item == null ? "Novo imóvel" : "Editar imóvel",
            item == null ? () -> select("imoveis") : () -> propertyDetail(item));
        EditText identificacao = ui.field(content, "Identificação", InputType.TYPE_CLASS_TEXT);
        String[] chaves = {"logradouro", "numero", "cidade", "estado", "cep"};
        String[] rotulos = {"Logradouro", "Número", "Cidade", "UF", "CEP"};
        EditText[] campos = new EditText[chaves.length];
        JSONObject endereco = item == null ? null : item.optJSONObject("endereco");
        if (item != null) identificacao.setText(item.optString("identificacao"));
        for (int i = 0; i < chaves.length; i++) {
            campos[i] = ui.field(content, rotulos[i], InputType.TYPE_CLASS_TEXT);
            if (endereco != null) campos[i].setText(endereco.optString(chaves[i]));
        }
        TextView mensagem = feedback(content);
        mensagem.setText("");
        Button salvar = ui.addButton(content, "Salvar imóvel", true, () -> {});
        salvar.setOnClickListener(view -> {
            JSONObject dados = new JSONObject();
            JSONObject localizacao = new JSONObject();
            try {
                for (int i = 0; i < chaves.length; i++) localizacao.put(chaves[i], required(campos[i]));
                dados.put("identificacao", required(identificacao));
                dados.put("endereco", localizacao);
            } catch (IllegalArgumentException | org.json.JSONException erro) {
                mensagem.setText("Informe a identificação e todos os campos do endereço.");
                return;
            }
            String rota = item == null ? "/api/v1/imoveis" : "/api/v1/imoveis/" + item.optLong("id");
            mutate(salvar, mensagem, rota, item == null ? "POST" : "PUT", dados, () -> select("imoveis"));
        });
    }

    private void saveProperty(JSONObject item, EditText identification, long addressId, Button save, TextView feedback) {
        try {
            if (addressId <= 0) throw new IllegalArgumentException();
            JSONObject body = new JSONObject().put("identificacao", required(identification)).put("enderecoId", addressId);
            if (item != null) body.put("statusVenda", item.opt("statusVenda"));
            String path = "/api/v1/imoveis" + (item == null ? "" : "/" + item.optLong("id"));
            mutate(save, feedback, path, item == null ? "POST" : "PUT", body, () -> select("imoveis"));
        } catch (IllegalArgumentException | org.json.JSONException error) {
            feedback.setText("Informe a identificação e selecione um endereço cadastrado.");
        }
    }

    private void budgets() {
        title("Orçamentos");
        if(owner()) {
            EditText id=ui.field(content,"Número do orçamento",InputType.TYPE_CLASS_NUMBER);
            TextView feedback=feedback(content);feedback.setText("Informe o número recebido da imobiliária.");
            Button open=ui.button("Consultar orçamento",true);
            content.addView(open,new LinearLayout.LayoutParams(-1,ui.dp(50)));
            open.setOnClickListener(view -> {
                try{
                    long number=positiveId(id);
                    open.setEnabled(false);feedback.setText("Consultando…");
                    request(session -> api.consultar("/api/v1/orcamentos/"+number,session),this::budgetDetail,feedback,open);
                }catch(Exception error){feedback.setText("Informe um número válido.");}
            });
            return;
        }
        ui.addButton(content,"Cadastrar orçamento",true,this::budgetForm);
        simpleList("/api/v1/orcamentos",(parent,item) -> ui.item(parent,money(value(item,"valor")),
                "Ocorrência nº "+value(item,"ocorrenciaId"),status(value(item,"status")),"list",() -> budgetDetail(item)));
    }

    private void budgetDetail(JSONObject item) {
        detail("Detalhe do orçamento",owner() ? this::dashboard : this::budgetPage);
        LinearLayout card=ui.card(content);
        ui.addText(card,money(value(item,"valor")),30,true);
        ui.addText(card,status(value(item,"status")),14,true);
        ui.addText(card,"Ocorrência nº "+value(item,"ocorrenciaId"),14,false);
        ui.addText(card,"Prestador nº "+value(item,"prestadorId"),14,false);
        ui.addText(card,"Execução prevista: "+date(value(item,"prazoEstimado")),14,false);
        ui.addText(card,"Válido até "+date(value(item,"prazoValidade")),14,false);
        if((manages()||owner()) && value(item,"status").equals("PENDENTE")) {
            TextView feedback=feedback(content);feedback.setText("");
            Button approve=ui.button("Aprovar orçamento",true);
            Button refuse=ui.button("Reprovar orçamento",false);
            boolean expired = budgetExpired(item);
            approve.setEnabled(!expired);
            if (expired) feedback.setText("Validade expirada.");
            content.addView(approve,new LinearLayout.LayoutParams(-1,ui.dp(50)));
            ui.space(content,10);
            content.addView(refuse,new LinearLayout.LayoutParams(-1,ui.dp(50)));
            approve.setOnClickListener(view -> budgetDecision(item,"aprovar",approve,feedback));
            refuse.setOnClickListener(view -> budgetDecision(item,"reprovar",refuse,feedback));
        }
    }

    private boolean budgetExpired(JSONObject item) {
        String validity = item.optString("prazoValidade");
        String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
                .format(new java.util.Date());
        return validity.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}") && validity.compareTo(today) < 0;
    }

    private void budgetDecision(JSONObject item,String action,Button button,TextView feedback) {
        new AlertDialog.Builder(this).setTitle(action.equals("aprovar")?"Aprovar orçamento?":"Reprovar orçamento?")
                .setMessage("Orçamento nº "+value(item,"id")+" · "+money(value(item,"valor")))
                .setNegativeButton("Voltar",null).setPositiveButton("Confirmar",(dialog,which) -> {
                    if ("aprovar".equals(action) && budgetExpired(item)) {
                        button.setEnabled(false);
                        feedback.setText("Validade expirada.");
                        return;
                    }
                    mutate(button,feedback,"/api/v1/orcamentos/"+value(item,"id")+"/"+action,
                            "POST",new JSONObject(),this::dashboard);
                }).show();
    }

    private void budgetForm() {
        detail("Novo orçamento",this::budgetPage);
        EditText occurrence=ui.field(content,"Número da ocorrência",InputType.TYPE_CLASS_NUMBER);
        EditText provider=ui.field(content,"Número do prestador",InputType.TYPE_CLASS_NUMBER);
        EditText service=ui.field(content,"Número do tipo de serviço",InputType.TYPE_CLASS_NUMBER);
        EditText amount=ui.field(content,"Valor (R$)",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText execution=dateField("Execução prevista");
        EditText validity=dateField("Validade do orçamento");
        TextView feedback=feedback(content);feedback.setText("");
        Button save=ui.button("Salvar orçamento",true);
        content.addView(save,new LinearLayout.LayoutParams(-1,ui.dp(50)));
        save.setOnClickListener(view -> {
            try{
                BigDecimal price=new BigDecimal(required(amount).replace(",","."));
                if(price.signum()<=0)throw new IllegalArgumentException();
                JSONObject body=new JSONObject();
                body.put("ocorrenciaId",positiveId(occurrence));body.put("prestadorId",positiveId(provider));
                body.put("tipoServicoId",positiveId(service));body.put("valor",price);
                body.put("prazoEstimado",required(execution));body.put("prazoValidade",required(validity));
                mutate(save,feedback,"/api/v1/orcamentos","POST",body,this::budgetPage);
            }catch(Exception error){feedback.setText("Preencha os números, o valor e as duas datas.");}
        });
    }

    private void solicitarOrcamento(JSONObject ocorrencia, Runnable back) {
        detail("Solicitar orçamento", () -> occurrenceDetail(ocorrencia, back));
        TextView mensagem = feedback(content);
        request(session -> api.listar("/api/v1/prestadores", session), lista -> {
            java.util.List<JSONObject> ativos = new java.util.ArrayList<>();
            for (int i = 0; i < lista.length(); i++) {
                JSONObject prestador = lista.optJSONObject(i);
                if (prestador != null && prestador.optBoolean("ativo") && prestador.optBoolean("possuiConta"))
                    ativos.add(prestador);
            }
            if (ativos.isEmpty()) {
                mensagem.setText("Nenhum prestador ativo com conta disponível.");
                return;
            }
            mensagem.setText("");
            String[] nomes = new String[ativos.size()];
            for (int i = 0; i < ativos.size(); i++) nomes[i] = value(ativos.get(i), "nome");
            Spinner prestador = spinner(content, "Prestador", nomes);
            Button enviar = ui.addButton(content, "Encaminhar solicitação", true, () -> {});
            enviar.setOnClickListener(view -> {
                JSONObject body = new JSONObject();
                try {
                    body.put("prestadorId", ativos.get(prestador.getSelectedItemPosition()).getLong("id"));
                } catch (org.json.JSONException error) {
                    mensagem.setText("Selecione um prestador válido.");
                    return;
                }
                mutate(enviar, mensagem, "/api/v1/orcamentos/solicitacoes/ocorrencias/" + ocorrencia.optLong("id"),
                    "POST", body, () -> {
                        occurrenceDetail(ocorrencia, back);
                        android.widget.Toast.makeText(this, "Solicitação encaminhada.", android.widget.Toast.LENGTH_SHORT).show();
                    });
            });
        }, mensagem, null);
    }

    private void solicitacoesDoPrestador() {
        detail("Solicitações de orçamento", this::dashboard);
        simpleList("/api/v1/orcamentos/solicitacoes", (parent, item) -> {
            long orcamento = item.optLong("orcamentoId");
            boolean disponivel = item.optBoolean("disponivel");
            ui.item(parent, value(item, "descricao"), value(item, "categoria"),
                orcamento > 0 ? "Orçamento enviado" : disponivel ? "Aguardando resposta" : "Indisponível",
                "list", () -> abrirSolicitacaoDoPrestador(item));
        });
    }

    private void abrirSolicitacaoDoPrestador(JSONObject item) {
        detail("Solicitação de orçamento", this::solicitacoesDoPrestador);
        ui.addText(content, value(item, "descricao"), 18, true);
        if (item.optLong("orcamentoId") > 0) {
            TextView mensagem = feedback(content);
            request(session -> api.consultar("/api/v1/orcamentos/" + item.optLong("orcamentoId"), session), orcamento -> {
                mensagem.setVisibility(View.GONE);
                ui.addText(content, money(value(orcamento, "valor")), 22, true);
                ui.addText(content, status(value(orcamento, "status")), 16, true);
                ui.addText(content, "Execução prevista: " + date(value(orcamento, "prazoEstimado")), 14, false);
                ui.addText(content, "Válido até " + date(value(orcamento, "prazoValidade")), 14, false);
            }, mensagem, null);
            return;
        }
        if (!item.optBoolean("disponivel")) {
            ui.addText(content, "Esta solicitação não está disponível para resposta.", 14, false);
            return;
        }
        EditText valor = ui.field(content, "Valor (R$)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText prazo = dateField("Execução prevista");
        EditText validade = dateField("Validade do orçamento");
        TextView mensagem = feedback(content);
        mensagem.setText("");
        Button enviar = ui.addButton(content, "Enviar orçamento", true, () -> {});
        enviar.setOnClickListener(view -> {
            JSONObject body = new JSONObject();
            try {
                BigDecimal preco = new BigDecimal(required(valor).replace(",", "."));
                if (preco.signum() <= 0) throw new IllegalArgumentException();
                body.put("valor", preco);
                body.put("prazoEstimado", required(prazo));
                body.put("prazoValidade", required(validade));
            } catch (IllegalArgumentException | org.json.JSONException error) {
                mensagem.setText("Informe um valor maior que zero e preencha as duas datas.");
                return;
            }
            mutate(enviar, mensagem, "/api/v1/orcamentos/solicitacoes/" + item.optLong("id") + "/responder",
                "POST", body, this::solicitacoesDoPrestador);
        });
    }

    private void more() {
        title("Mais");
        if(manages()) {
            ui.item(content,"Vínculos","Participantes e imóveis","","house",admin::links);
            ui.item(content,"Ocorrências","Consulte os problemas e o andamento","","list",() -> select("ocorrencias"));
            ui.item(content,"Imóveis","Consulte os imóveis cadastrados","","house",() -> select("imoveis"));
            ui.item(content,"Contratos","Consulte os contratos cadastrados","","list",this::contracts);
            ui.item(content,"Orçamentos","Valores, validade e aprovação","","list",this::budgetPage);
            ui.item(content,"Ordens de serviço","Acompanhe a execução","","list",this::orders);
            ui.item(content,"Prestadores","Consulte os profissionais","","person",this::providers);
            ui.item(content,"Empresas","Cadastros de imobiliárias","","house",this::companies);
        }
        if(role.equals("ADMINISTRADOR"))ui.item(content,"Segurança e permissões","Perfis de acesso e auditoria",
                "","shield",this::security);
        ui.item(content,"Status da API","Disponibilidade do serviço compartilhado","","shield",admin::apiStatus);
        ui.item(content,"Ajuda e acessibilidade","Guia do perfil e opções de leitura","","more",admin::help);
        if(role.equals("ADMINISTRADOR"))ui.item(content,"Configurações do sistema","Parâmetros e permissões","","shield",admin::settings);
        ui.item(content,"Meu perfil",account.optString("email"),"","person",() -> select("perfil"));
    }

    private void budgetPage() { detail("Orçamentos",this::dashboard);budgets(); }

    void contracts() {
        detail("Contratos",this::dashboard);
        if(manages())ui.addButton(content,"Cadastrar contrato",true,() -> admin.contractForm(null));
        simpleList("/api/v1/contratos",(parent,item) -> ui.item(parent,
                "Contrato "+value(item,"numeroContrato"),"Imóvel nº "+value(item,"imovelId"),
                status(value(item,"status")),"list",() -> contractDetail(item)));
    }

    void contractDetail(JSONObject item) {
        detail("Detalhe do contrato",this::contracts);
        LinearLayout card=ui.card(content);
        ui.addText(card,"Contrato "+value(item,"numeroContrato"),22,true);
        ui.addText(card,status(value(item,"status")),14,true);
        ui.addText(card,"Aluguel: "+money(value(item,"valorAluguel")),18,true);
        TextView property = ui.text("Imóvel nº " + value(item,"imovelId"),14,Ui.NAVY,false);
        card.addView(property);
        ui.addText(card,"Início: "+date(value(item,"dataInicio")),14,false);
        ui.addText(card,"Término: "+date(value(item,"dataFim")),14,false);
        ui.addText(card,"Dia de vencimento: "+value(item,"diaVencimento"),14,false);
        TextView owner = ui.text("Proprietário nº " + value(item,"proprietarioId"),14,Ui.NAVY,false);
        TextView tenant = ui.text("Inquilino nº " + value(item,"inquilinoId"),14,Ui.NAVY,false);
        card.addView(owner);
        card.addView(tenant);
        if(!item.isNull("observacao"))ui.addText(card,value(item,"observacao"),14,false);
        if (manages()) {
            loadContractNames(item, card, property, owner, tenant);
            ui.addButton(content, "Editar contrato", false, () -> admin.contractForm(item));
            ui.addButton(content, "Alterar status", false, () -> contractStatusForm(item));
        }
    }

    private void loadContractNames(JSONObject contract, LinearLayout card, TextView property,
                                   TextView owner, TextView tenant) {
        long propertyId = contract.optLong("imovelId");
        if (propertyId > 0) {
            TextView message = feedback(card);
            message.setText("");
            request(session -> api.consultar("/api/v1/imoveis/" + propertyId, session), result -> {
                String name = result.optString("identificacao", "").trim();
                if (!name.isEmpty()) property.setText("Imóvel: " + name + " · nº " + propertyId);
            }, message, null);
        }
        long ownerId = contract.optLong("proprietarioId");
        long tenantId = contract.optLong("inquilinoId");
        TextView message = feedback(card);
        message.setText("");
        request(session -> api.listar("/api/v1/vinculos/participantes", session), participants -> {
            for (int i = 0; i < participants.length(); i++) {
                JSONObject person = participants.optJSONObject(i);
                if (person == null) continue;
                long id = person.optLong("id");
                String name = person.optString("nome", "").trim();
                if (id <= 0 || name.isEmpty()) continue;
                if (id == ownerId) owner.setText("Proprietário: " + name + " · nº " + id);
                if (id == tenantId) tenant.setText("Inquilino: " + name + " · nº " + id);
            }
        }, message, null);
    }

    private void contractStatusForm(JSONObject contract) {
        if (!manages()) return;
        detail("Alterar status do contrato", () -> contractDetail(contract));
        String current = contract.optString("status");
        String[] states = {"RASCUNHO", "ATIVO", "ENCERRADO", "CANCELADO", "VENCIDO"};
        Spinner state = spinner(content, "Novo status", states);
        for (int i = 0; i < states.length; i++) {
            if (states[i].equals(current)) state.setSelection(i);
        }
        TextView feedback = feedback(content);
        Button save = ui.addButton(content, "Salvar status", true, () -> {});
        save.setOnClickListener(view -> {
            String selected = String.valueOf(state.getSelectedItem());
            if (selected.equals(current)) {
                feedback.setText("Selecione um status diferente.");
                return;
            }
            mutate(save, feedback, "/api/v1/contratos/" + contract.optLong("id") + "/status?status=" + selected,
                    "PATCH", null, this::contracts);
        });
    }

    private void orders() {
        detail("Ordens de serviço",this::dashboard);
        ui.addButton(content,"Nova ordem de serviço",true,this::orderForm);
        listOrders(this::orders);
    }

    private void listOrders(Runnable back) {
        simpleList("/api/v1/ordens-servico",(parent,item) -> ui.item(parent,
                "Ordem nº "+value(item,"id"),"Previsão: "+date(value(item,"dataConclusaoPrevista")),
                status(value(item,"status")),"list",() -> orderDetail(item, back)));
    }

    private void providerSchedule() {
        title("Agenda");
        TextView mensagem = feedback(content);
        request(session -> api.listar("/api/v1/ordens-servico", session), list -> {
            java.util.List<JSONObject> previstas = new java.util.ArrayList<>();
            for (int i = 0; i < list.length(); i++) {
                JSONObject ordem = list.optJSONObject(i);
                if (ordem != null && java.util.Arrays.asList("PENDENTE", "EM_EXECUCAO").contains(ordem.optString("status"))
                    && !ordem.isNull("dataConclusaoPrevista")) previstas.add(ordem);
            }
            if (previstas.isEmpty()) {
                mensagem.setText("Nenhuma ordem pendente com prazo previsto.");
                return;
            }
            mensagem.setVisibility(View.GONE);
            previstas.sort(java.util.Comparator.comparing(ordem -> ordem.isNull("visitaPrevistaEm")
                ? ordem.optString("dataConclusaoPrevista") : ordem.optString("visitaPrevistaEm")));
            for (JSONObject ordem : previstas) {
                String visita = visitaFormatada(ordem);
                String prazo = "Conclusão prevista: " + date(value(ordem, "dataConclusaoPrevista"));
                ui.item(content, "Ordem nº " + value(ordem, "id"), visita.isEmpty() ? prazo : "Visita: " + visita + "\n" + prazo,
                    status(value(ordem, "status")), "list", () -> orderDetail(ordem, () -> select("agenda")));
            }
        }, mensagem, null);
    }

    private void orderDetail(JSONObject item, Runnable back) {
        detail("Detalhe da ordem", back);
        LinearLayout card=ui.card(content);
        ui.addText(card,"Ordem nº "+value(item,"id"),22,true);
        ui.addText(card,status(value(item,"status")),15,true);
        ui.addText(card,"Orçamento nº "+value(item,"orcamentoId"),14,false);
        ui.addText(card,"Início: "+date(value(item,"dataInicio")),14,false);
        ui.addText(card,"Previsão: "+date(value(item,"dataConclusaoPrevista")),14,false);
        ui.addText(card,"Conclusão: "+date(value(item,"dataConclusaoReal")),14,false);
        ui.addText(card,value(item,"observacoesExecucao"),14,false);
        String visita = visitaFormatada(item);
        if (!visita.isEmpty()) ui.addText(card, "Visita: " + visita, 14, false);
        long budgetId = item.optLong("orcamentoId");
        boolean prestadorDaLista = usaApiDoSite() && "PRESTADOR".equals(role);
        if (budgetId > 0 && (manages() || prestadorDaLista)) {
            LinearLayout summary = ui.card(content);
            ui.addText(summary, "Orçamento vinculado", 16, true);
            TextView message = feedback(summary);
            request(session -> api.consultar("/api/v1/orcamentos/" + budgetId, session), budget -> {
                if (budget.optLong("id") != budgetId) {
                    message.setText("Orçamento indisponível para consulta.");
                    return;
                }
                message.setVisibility(View.GONE);
                if (!budget.isNull("valor")) ui.addText(summary, "Valor do orçamento: " + money(value(budget, "valor")), 14, true);
                if (budget.optLong("ocorrenciaId") > 0)
                    ui.addText(summary, "Ocorrência nº " + value(budget, "ocorrenciaId"), 14, false);
                if (budget.optLong("prestadorId") > 0)
                    ui.addText(summary, "Prestador nº " + value(budget, "prestadorId"), 14, false);
            }, message, null);
        }
        if (!manages() && !prestadorDaLista) return;
        if (usaApiDoSite() && java.util.Arrays.asList("PENDENTE", "EM_EXECUCAO").contains(item.optString("status"))) {
            ui.addButton(content, visita.isEmpty() ? "Agendar visita" : "Remarcar visita", false,
                () -> agendarVisita(item, back));
        }
        TextView feedback=feedback(content);feedback.setText("");
        String path="/api/v1/ordens-servico/"+value(item,"id");
        if(value(item,"status").equals("PENDENTE")) {
            Button start=ui.button("Iniciar execução",true);
            content.addView(start,new LinearLayout.LayoutParams(-1,ui.dp(50)));
            start.setOnClickListener(view -> mutate(start,feedback,path+"/iniciar","POST",new JSONObject(),back));
        } else if(value(item,"status").equals("EM_EXECUCAO")) {
            EditText notes=ui.field(content,"Observações da execução",InputType.TYPE_CLASS_TEXT);
            notes.setText(item.optString("observacoesExecucao",""));
            Button save=ui.button("Salvar observações",false);
            content.addView(save,new LinearLayout.LayoutParams(-1,ui.dp(50)));
            save.setOnClickListener(view -> {
                try {
                    JSONObject body=new JSONObject();body.put("observacoesExecucao",required(notes));
                    mutate(save,feedback,path+"/execucao","PATCH",body,back);
                }catch(Exception error){feedback.setText("Informe as observações.");}
            });
            ui.space(content,12);
            Button finish=ui.button("Concluir serviço",true);
            content.addView(finish,new LinearLayout.LayoutParams(-1,ui.dp(50)));
            finish.setOnClickListener(view -> new AlertDialog.Builder(this).setTitle("Concluir serviço?")
                    .setMessage("Confirmar a conclusão desta ordem?").setNegativeButton("Voltar",null)
                    .setPositiveButton("Concluir",(dialog,which) ->
                            mutate(finish,feedback,path+"/concluir","POST",new JSONObject(),back)).show());
        }
    }

    private String visitaFormatada(JSONObject ordem) {
        String dataHora = ordem.optString("visitaPrevistaEm", "");
        return dataHora.length() >= 16 ? date(dataHora) + " às " + dataHora.substring(11, 16) : "";
    }

    private void agendarVisita(JSONObject ordem, Runnable back) {
        detail("Agendar visita", () -> orderDetail(ordem, back));
        EditText dia = dateField("Data da visita");
        EditText horario = ui.field(content, "Horário da visita", InputType.TYPE_CLASS_DATETIME);
        horario.setFocusable(false);
        horario.setHint("Selecionar horário");
        String atual = ordem.optString("visitaPrevistaEm", "");
        if (atual.length() >= 16) {
            dia.setText(atual.substring(0, 10));
            horario.setText(atual.substring(11, 16));
        }
        horario.setOnClickListener(view -> {
            Calendar agora = Calendar.getInstance(java.util.TimeZone.getTimeZone("America/Sao_Paulo"));
            new android.app.TimePickerDialog(this, (picker, hora, minuto) ->
                horario.setText(String.format(Locale.ROOT, "%02d:%02d", hora, minuto)),
                agora.get(Calendar.HOUR_OF_DAY), agora.get(Calendar.MINUTE), true).show();
        });
        ui.addText(content, "Horário de Brasília", 14, false);
        TextView mensagem = feedback(content);
        mensagem.setText("");
        Button salvar = ui.addButton(content, "Salvar visita", true, () -> {});
        salvar.setOnClickListener(view -> {
            JSONObject body = new JSONObject();
            try {
                body.put("visitaPrevistaEm", required(dia) + "T" + required(horario));
            } catch (IllegalArgumentException | org.json.JSONException error) {
                mensagem.setText("Selecione a data e o horário da visita.");
                return;
            }
            mutate(salvar, mensagem, "/api/v1/ordens-servico/" + ordem.optLong("id") + "/visita", "PATCH", body, back);
        });
    }

    private void orderForm() {
        detail("Nova ordem de serviço",this::orders);
        EditText budget=ui.field(content,"Número do orçamento aprovado",InputType.TYPE_CLASS_NUMBER);
        EditText deadline=dateField("Conclusão prevista");
        TextView feedback=feedback(content);feedback.setText("");
        Button save=ui.button("Criar ordem",true);
        content.addView(save,new LinearLayout.LayoutParams(-1,ui.dp(50)));
        save.setOnClickListener(view -> {
            try {
                JSONObject body=new JSONObject();
                body.put("orcamentoId",positiveId(budget));body.put("dataConclusaoPrevista",required(deadline));
                mutate(save,feedback,"/api/v1/ordens-servico","POST",body,this::orders);
            }catch(Exception error){feedback.setText("Informe um orçamento aprovado e a data.");}
        });
    }

    private void providers() {
        if (!manages()) return;
        detail("Prestadores", this::dashboard);
        ui.addButton(content, "Novo prestador", true, () -> providerForm(null));
        simpleList("/api/v1/prestadores", (parent, item) -> ui.item(parent, value(item, "nome"),
                value(item, "tipoPessoa"), item.optBoolean("ativo") ? "Ativo" : "Inativo",
                "person", () -> providerForm(item)));
    }

    private void providerForm(JSONObject item) {
        if (!manages()) return;
        detail(item == null ? "Novo prestador" : "Editar prestador", this::providers);
        EditText name = ui.campoNome(content, "Nome");
        Spinner personType = spinner(content, "Tipo de pessoa", new String[]{"Pessoa física", "Pessoa jurídica"});
        EditText document = ui.field(content, "CPF / CNPJ", InputType.TYPE_CLASS_TEXT);
        if (item != null) {
            name.setText(value(item, "nome"));
            personType.setSelection("PJ".equals(item.optString("tipoPessoa")) ? 1 : 0);
            document.setText(value(item, "documento"));
        }
        TextView feedback = feedback(content);
        Button save = ui.addButton(content, "Salvar prestador", true, () -> {});
        save.setOnClickListener(view -> {
            try {
                JSONObject body = new JSONObject().put("nome", required(name))
                        .put("tipoPessoa", personType.getSelectedItemPosition() == 1 ? "PJ" : "PF")
                        .put("documento", required(document));
                if (item != null) body.put("empresaId", item.opt("empresaId"));
                String path = "/api/v1/prestadores" + (item == null ? "" : "/" + item.optLong("id"));
                mutate(save, feedback, path, item == null ? "POST" : "PUT", body, this::providers);
            } catch (IllegalArgumentException | org.json.JSONException error) {
                feedback.setText("Informe o nome e o CPF ou CNPJ.");
            }
        });
        if (item != null && item.optBoolean("ativo")) {
            ui.addButton(content, "Desativar prestador", false, () -> new AlertDialog.Builder(this)
                    .setTitle("Desativar prestador?")
                    .setNegativeButton("Voltar", null)
                    .setPositiveButton("Desativar", (dialog, which) -> mutate(null, feedback,
                            "/api/v1/prestadores/" + item.optLong("id"), "DELETE", null, this::providers))
                    .show());
        }
    }

    void companies() { admin.companies(); }
    private void services() {
        detail("Tipos de serviço",this::dashboard);
        simpleList("/api/v1/tipos-servico",(parent,item) -> ui.item(parent,value(item,"nome"),"Tipo nº "+value(item,"id"),
                item.optBoolean("ativo")?"Ativo":"Inativo","list",() -> explain(value(item,"nome"),"Consulte a imobiliária para receber solicitações deste serviço.")));
    }

    void security() {
        detail("Segurança e permissões",this::dashboard);
        ui.info(content,"Acesso por cadastro","O perfil é definido no cadastro do usuário. Cada operação é autorizada de acordo com esse perfil.","shield");
        String[][] matrix={{"Administrador","Usuários, auditoria e gestão imobiliária"},
                {"Gestor","Imóveis, contratos, orçamentos e ordens"},
                {"Proprietário","Ocorrências vinculadas e aprovação de orçamentos autorizados"},
                {"Inquilino","Ocorrências vinculadas ao imóvel"},
                {"Prestador","Consulta dos tipos de serviço"}};
        for(String[] entry:matrix) {
            LinearLayout card=ui.card(content);
            ui.addText(card,entry[0],15,true);
            card.addView(ui.text(entry[1],13,Ui.MUTED,false));
        }
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,android.content.Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if (capturaOcorrencia != null && (requestCode == EvidenciasOcorrencia.GALERIA || requestCode == EvidenciasOcorrencia.CAMERA)) {
            capturaOcorrencia.receber(requestCode, resultCode, data);
        }
        if(requestCode==701 && resultCode==RESULT_OK && data!=null && data.getData()!=null)admin.exportAudit(data.getData());
    }

    private void profile() {
        title("Meu perfil");
        LinearLayout card = ui.card(content);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        String name = account.optString("nome", "").trim();
        TextView avatar = ui.text(name.isEmpty() ? "N" : name.substring(0, 1).toUpperCase(Locale.ROOT),
                25, Color.WHITE, true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(ui.background(Ui.BLUE, 32));
        card.addView(avatar, new LinearLayout.LayoutParams(ui.dp(64), ui.dp(64)));
        ui.space(card, 10);
        TextView displayName = ui.text(name, 22, Ui.NAVY, true);
        displayName.setGravity(Gravity.CENTER);
        card.addView(displayName);
        TextView email = ui.text(account.optString("email"), 14, Ui.MUTED, false);
        email.setGravity(Gravity.CENTER);
        card.addView(email);
        ui.space(card, 10);
        card.addView(ui.statusBadge("Perfil: " + roleName()));
        ui.space(card, 8);
        card.addView(ui.text("Número do cadastro: " + account.optLong("id"), 13, Ui.MUTED, false));
        if (usaApiDoSite()) {
            ui.item(content, "Editar dados pessoais", "Nome, e-mail e documentos mascarados", "", "person",
                () -> editarMeuPerfil(""));
        }
        if (usaApiDoSite() && "PRESTADOR".equals(role)) {
            ui.item(content, "Minhas categorias", "Gerencie os serviços que você oferece", "", "list",
                () -> minhasCategorias(""));
        }
        ui.item(content, "Notificações", "Consulte suas notificações", "", "bell", admin::notifications);
        ui.item(content, "Ajuda e suporte", "Contato e opções de acessibilidade", "", "shield", admin::help);
        Button signOut = ui.addButton(content,"Sair da conta",false,() -> new AlertDialog.Builder(this)
                .setTitle("Sair do NEXORA?").setNegativeButton("Voltar",null)
                .setPositiveButton("Sair",(dialog,which) -> login("Sessão encerrada.")).show());
        signOut.setBackground(ui.background(ui.softRed(), 14));
        signOut.setTextColor(ui.redText());
    }

    private void editarMeuPerfil(String aviso) {
        detail("Editar dados pessoais", () -> select("perfil"));
        if (!aviso.isEmpty()) ui.addText(content, aviso, 14, true);
        TextView mensagem = feedback(content);
        Button atualizar = ui.addButton(content, "Atualizar dados", false, () -> editarMeuPerfil(""));
        atualizar.setEnabled(false);
        request(sessao -> api.consultar("/api/v1/usuarios/me", sessao), dados -> {
            mensagem.setVisibility(View.GONE);
            atualizar.setEnabled(true);
            EditText nome = ui.campoNome(content, "Nome");
            nome.setText(dados.optString("nome"));
            EditText email = ui.field(content, "E-mail", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
            String emailAtual = dados.optString("email");
            email.setText(emailAtual);
            boolean emailEditavel = !"ADMINISTRADOR".equals(role);
            email.setEnabled(emailEditavel);
            if (!emailEditavel) ui.addText(content, "O e-mail do administrador é gerenciado internamente.", 13, false);

            LinearLayout protegidos = ui.card(content);
            ui.addText(protegidos, "Dados protegidos", 16, true);
            ui.addText(protegidos, "Perfil: " + roleName(), 14, false);
            mostrarDocumentoMascarado(protegidos, dados, "cpfMascarado", "CPF");
            mostrarDocumentoMascarado(protegidos, dados, "cnpjMascarado", "CNPJ");
            ui.addText(protegidos, "Perfil, documentos e vínculo com imóvel são gerenciados separadamente.", 13, false);

            TextView retorno = feedback(content);
            retorno.setText("");
            if (dados.has("emailPendente") && !dados.isNull("emailPendente")
                    && !dados.optString("emailPendente").isEmpty()) {
                ui.addText(content, "Confirmação pendente: " + dados.optString("emailPendente"), 14, false);
                Button reenviar = ui.button("Reenviar confirmação", false);
                content.addView(reenviar);
                reenviar.setOnClickListener(view -> mutate(reenviar, retorno, "/api/v1/usuarios/me/email/reenviar",
                    "POST", null, () -> editarMeuPerfil("Solicitação de reenvio recebida.")));
            }

            Button salvar = ui.button("Salvar dados pessoais", true);
            content.addView(salvar);
            salvar.setOnClickListener(view -> {
                if (saving) return;
                String novoNome = nome.getText().toString().trim();
                String novoEmail = email.getText().toString().trim();
                if (novoNome.isEmpty() || novoNome.length() > 255 || (emailEditavel
                        && (!android.util.Patterns.EMAIL_ADDRESS.matcher(novoEmail).matches() || novoEmail.length() > 255))) {
                    retorno.setText("Informe um nome e um e-mail válidos.");
                    return;
                }
                try {
                    JSONObject pedido = new JSONObject().put("nome", novoNome);
                    if (emailEditavel && !novoEmail.equalsIgnoreCase(emailAtual)) pedido.put("email", novoEmail);
                    saving = true;
                    salvar.setEnabled(false);
                    retorno.setText("Salvando…");
                    request(sessao -> {
                        api.alterar("/api/v1/usuarios/me", "PUT", pedido, sessao);
                        return api.perfil(sessao);
                    }, atual -> {
                        account = atual;
                        editarMeuPerfil("Dados pessoais atualizados.");
                    }, retorno, salvar);
                } catch (org.json.JSONException erro) {
                    retorno.setText("Não foi possível preparar a alteração.");
                }
            });
        }, mensagem, atualizar);
    }

    private void mostrarDocumentoMascarado(LinearLayout card, JSONObject dados, String campo, String rotulo) {
        if (dados.has(campo) && !dados.isNull(campo)) {
            String valor = dados.optString(campo);
            if (valor.contains("*") || valor.contains("•")) ui.addText(card, rotulo + ": " + valor, 14, false);
        }
    }

    private void minhasCategorias(String aviso) {
        detail("Minhas categorias", () -> select("perfil"));
        if (!aviso.isEmpty()) ui.addText(content, aviso, 14, true);
        TextView mensagem = feedback(content);
        Button atualizar = ui.addButton(content, "Atualizar categorias", false, () -> minhasCategorias(""));
        atualizar.setEnabled(false);
        request(sessao -> {
            JSONObject prestador = api.consultar("/api/v1/prestadores/me", sessao);
            return new JSONArray[] {api.categoriasCadastro(), prestador.optJSONArray("categorias")};
        }, resposta -> {
            atualizar.setEnabled(true);
            mensagem.setVisibility(View.GONE);
            LinearLayout lista = ui.column();
            content.addView(lista);
            SelecaoCategorias selecao = new SelecaoCategorias();
            selecao.mostrar(this, lista, resposta[0], resposta[1]);
            TextView retorno = feedback(content);
            retorno.setText("");
            Button salvar = ui.addButton(content, "Salvar categorias", true, () -> {});
            salvar.setOnClickListener(view -> {
                try {
                    JSONObject dados = new JSONObject().put("categorias", selecao.paraApi());
                    mutate(salvar, retorno, "/api/v1/prestadores/me/categorias", "PUT", dados,
                        () -> minhasCategorias("Categorias atualizadas."));
                } catch (IllegalArgumentException erro) {
                    retorno.setText(erro.getMessage());
                } catch (org.json.JSONException erro) {
                    retorno.setText("Não foi possível preparar as categorias.");
                }
            });
        }, mensagem, atualizar);
    }

    private void unavailable(String title,String explanation,String icon) {ui.info(content,title,explanation,icon);}
    void simpleList(String path,RenderItem renderer) {
        TextView feedback=feedback(content);
        request(session -> api.listar(path,session),list -> {
            feedback.setVisibility(View.GONE);filterList(content,list,false,renderer);
        },feedback,null);
    }
    TextView feedback(LinearLayout parent) {
        TextView feedback=ui.text("Carregando…",14,Ui.MUTED,false);
        feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        parent.addView(feedback);ui.space(parent,12);return feedback;
    }
    private void empty(LinearLayout parent,String text) {ui.info(parent,"Nenhum registro",text,"list");}

    Spinner spinner(LinearLayout parent,String title,String[] options) {
        ui.addText(parent,title,12,true);
        Spinner result=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        result.setAdapter(adapter);
        result.setBackground(ui.outlined(ui.surface(),12));
        result.setContentDescription(title);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,ui.dp(50));
        params.bottomMargin=ui.dp(16);parent.addView(result,params);return result;
    }
    EditText dateField(String label) {
        EditText field=ui.field(content,label,InputType.TYPE_CLASS_TEXT);
        field.setFocusable(false);field.setHint("Selecionar data");
        field.setOnClickListener(view -> {
            Calendar today=Calendar.getInstance();
            new DatePickerDialog(this,(picker,year,month,day) ->
                    field.setText(String.format(Locale.ROOT,"%04d-%02d-%02d",year,month+1,day)),
                    today.get(Calendar.YEAR),today.get(Calendar.MONTH),today.get(Calendar.DAY_OF_MONTH)).show();
        });
        return field;
    }
    String required(EditText field) {
        String result=field.getText().toString().trim();
        if(result.isEmpty())throw new IllegalArgumentException();
        return result;
    }
    private long positiveId(EditText field) {
        long result=Long.parseLong(required(field));
        if(result<=0)throw new IllegalArgumentException();
        return result;
    }
    void mutate(Button button,TextView feedback,String path,String method,JSONObject body,Runnable success) {
        if(saving)return;
        saving=true;
        if(button!=null)button.setEnabled(false);feedback.setText("Salvando…");
        request(session -> {api.alterar(path,method,body,session);return true;},value -> success.run(),feedback,button);
    }
    <T> void request(Operation<T> operation,Result<T> success,TextView feedback,Button button) {
        request(operation, success, feedback, button, () -> {});
    }

    <T> void request(Operation<T> operation,Result<T> success,TextView feedback,Button button,Runnable failure) {
        request(operation, success, feedback, button, error -> failure.run());
    }

    <T> void request(Operation<T> operation,Result<T> success,TextView feedback,Button button,
                     java.util.function.Consumer<Exception> failure) {
        int current=generation; String session=token;
        worker.execute(() -> {
            try {
                T result=operation.run(session);
                deliver(current,() -> success.accept(result));
            }catch(Exception error){
                deliver(current,() -> {
                    if(error instanceof NexoraApi.HttpError && ((NexoraApi.HttpError)error).status==401 && token!=null) {
                        login("Sua sessão expirou. Entre novamente.");return;
                    }
                    saving=false;
                    if(button!=null)button.setEnabled(true);
                    feedback.setText(errorMessage(error,token==null));
                    failure.accept(error);
                });
            }
        });
    }
    private void deliver(int current,Runnable action) {
        runOnUiThread(() -> {if(!isFinishing() && !isDestroyed() && current==generation)action.run();});
    }
    private String errorMessage(Exception error,boolean login) {
        if(error instanceof IllegalStateException && error.getMessage()!=null)return error.getMessage();
        if(error instanceof NexoraApi.HttpError) {
            int code=((NexoraApi.HttpError)error).status;
            if(login && (code==401||code==403))return "Confira o e-mail e a senha.";
            if(code==403)return "Seu perfil não tem autorização para esta operação.";
            if(code==429)return "Aguarde um pouco antes de tentar novamente.";
            if(code==404)return "Serviço ou registro não encontrado. Confira os dados e tente novamente.";
            if(code==400||code==409||code==422)return "Confira os dados e a situação do registro antes de tentar novamente.";
            return "O serviço está indisponível no momento (HTTP "+code+").";
        }
        return "Não foi possível conectar. Confira sua internet e tente novamente.";
    }
    private void explain(String title,String message) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("Entendi",null).show();
    }
    static String value(JSONObject item,String field) {
        return item==null || item.isNull(field) ? "—" : item.optString(field,"—");
    }
    String date(String value) {
        if(value.length()<10)return value;
        return value.substring(8,10)+"/"+value.substring(5,7)+"/"+value.substring(0,4);
    }
    String money(String value) {
        try{return NumberFormat.getCurrencyInstance(new Locale("pt","BR")).format(new BigDecimal(value));}
        catch(NumberFormatException invalid){return "Valor não informado";}
    }
    String status(String value) {
        switch(value.toUpperCase(Locale.ROOT)) {
            case "ABERTA":return "Aberta";
            case "BAIXA":return "Baixa";
            case "MEDIA":return "Média";
            case "ALTA":return "Alta";
            case "URGENTE":return "Urgente";
            case "EM_ANALISE":return "Em análise";
            case "APROVADA":return "Aprovada";
            case "REPROVADA":return "Reprovada";
            case "EM_ORCAMENTO":return "Em orçamento";
            case "EM_EXECUCAO":return "Em execução";
            case "CONCLUIDA":case "CONCLUIDO":return "Concluída";
            case "ENCERRADA":return "Encerrada";
            case "PAUSADA":return "Pausada";
            case "CANCELADA":return "Cancelada";
            case "PENDENTE":return "Pendente";
            case "APROVADO":return "Aprovado";
            case "REPROVADO":return "Reprovado";
            case "ADMINISTRADOR":return "Administrador";
            case "PROPRIETARIO":return "Proprietário";
            case "INQUILINO":return "Inquilino";
            case "GESTOR":return "Gestor";
            case "PRESTADOR":return "Prestador";
            case "INTERESSADO":return "Perfil legado";
            default:return value.replace('_',' ');
        }
    }
    @Override public void onBackPressed() {
        if(backAction!=null){backAction.run();return;}
        super.onBackPressed();
    }
    @Override protected void onDestroy() {
        generation++;
        capturaOcorrencia = null;worker.shutdownNow();super.onDestroy();
    }
    private static final class Session {
        final String token;
        final JSONObject profile;
        Session(String token,JSONObject profile){this.token=token;this.profile=profile;}
    }
}
