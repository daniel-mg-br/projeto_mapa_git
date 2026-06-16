package graficos;

import javax.swing.*; 
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.datatransfer.*;
import java.awt.image.BufferedImage;
import java.io.File;
import grafo.*;
import parsing.ConverteOSM;
import dijkstra.*;
import graficos.components.PainelMapa;
import java.util.List;
import java.util.Map;

/**
 * Janela principal e contêiner mestre da aplicação (JFrame).
 * Atua como a controla principal do sistema de navegação, integrando
 * os componentes visuais do menu lateral, da a barra de status, a
 * renderização gráfica do mapa e a execução do algoritmo de Dijkstra.
 */
@SuppressWarnings("serial")
public class JanelaPrincipal extends JFrame {
	/** A estrutura de dados (grafo) que armazena as ruas e seus cruzamentos do mapa carregado.*/
	private ListaAdjacencia grafo;
	
	/** O componente que desenha o mapa na tela e captura os cliques.*/
	private PainelMapa painelMapa;
	
	/** Caixa de texto lateral que exibe as estatísticas do caminho mínimo passo a passo.*/
	private JTextArea areaEstatisticas;
	
	/** Barra inferior de mensagens que orienta e dá feedbacks ao usuário.*/
	private JLabel lblStatus;
	
	/** Botão de comando para iniciar o cálculo do caminho mínimo com Dijkstra.*/
	private JButton btnCalcular;
	
	/**
	 * Construtor padrão de interface. Configura os parâmetros fundamentais da janela do
	 * sistema operacional e chama a construção dos componentes internos.
	 */
	public JanelaPrincipal() {
		setTitle("Sistema de Navegação Dijkstra");
		setSize(1200, 800);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setLocationRelativeTo(null);	// Centraliza a janela no monitor do computador ao iniciar.
		setLayout(new BorderLayout());	// Usa o BorderLayout para dividir a tela em regiões.
		
		inicializarComponentes();
	}
	
	/**
	 * Constrói e organiza hierarquicamente todos os elementos visuais da tela.
	 * Configura os painéis de opções, ferramentas do mouse, caixas de rolagem e atalhos.
	 */
	@SuppressWarnings("unused")
	private void inicializarComponentes() {
		// Painel lateral esquerdo (menu de configurações).
		JPanel painelLateral = new JPanel();
		painelLateral.setPreferredSize(new Dimension(300, 0));	// Fixa a largura em 300px.
		painelLateral.setLayout(new BoxLayout(painelLateral, BoxLayout.Y_AXIS));	// Organiza os itens de cima para baixo.
		painelLateral.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));	// Margem interna.
		
		// Botão para carregar o arquivo .osm
		JButton btnCarregar = new JButton("Abrir Mapa (.osm)");
		btnCarregar.setAlignmentX(Component.CENTER_ALIGNMENT);
		btnCarregar.addActionListener(e -> carregarArquivo());
		
		// Painel de opções de visualização
		JPanel pnlOpcoes = new JPanel(new GridLayout(0, 1));	// Grade de 1 coluna com linhas automáticas.	
		pnlOpcoes.setBorder(new TitledBorder("Opções de Visualização"));
		
		// Check boxes com as opções (toggles) de visualização do mapa
		JCheckBox chckVertices = new JCheckBox("Plotar Vértices");
		JCheckBox chckNumerar = new JCheckBox("Numerar Vértices");
		JCheckBox chckRotular = new JCheckBox("Rotular Arestas (peso)");
		JCheckBox chckNegritoV = new JCheckBox("Negritar Vértices");
		JCheckBox chckNegritoA = new JCheckBox("Negritar Arestas");
		JCheckBox chckMaoUnica = new JCheckBox("Destacar Mão Única");
		
		// Vincula as ações das caixas de seleção diretamente aos toggles de pintura do PainelMapa.
		chckVertices.addActionListener(e -> painelMapa.setPlotarVertices(chckVertices.isSelected()));
		chckNumerar.addActionListener(e -> painelMapa.setNumerarVertices(chckNumerar.isSelected()));
		chckRotular.addActionListener(e -> painelMapa.setRotularArestas(chckRotular.isSelected()));
		chckNegritoV.addActionListener(e -> painelMapa.setNegritarVertices(chckNegritoV.isSelected()));
		chckNegritoA.addActionListener(e -> painelMapa.setNegritarArestas(chckNegritoA.isSelected()));
		chckMaoUnica.addActionListener(e -> painelMapa.setDestacarMaoUnica(chckMaoUnica.isSelected()));	
		
		pnlOpcoes.add(chckVertices);
		pnlOpcoes.add(chckNumerar);
		pnlOpcoes.add(chckRotular);
		pnlOpcoes.add(chckNegritoV);
		pnlOpcoes.add(chckNegritoA);
		pnlOpcoes.add(chckMaoUnica);
		
		// Painel de ferramentas do mouse (sistema de modos).
		JPanel pnlFerramentas = new JPanel();
		pnlFerramentas.setLayout(new BoxLayout(pnlFerramentas, BoxLayout.Y_AXIS));
		pnlFerramentas.setBorder(new TitledBorder("Ferramenta do Mouse"));
		pnlFerramentas.setAlignmentX(Component.CENTER_ALIGNMENT);
		pnlFerramentas.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
		
		// Botões estilo "radio" para seleção dos modos de uso.
		JRadioButton rbNavegacao = new JRadioButton("Traçar Rota", true);
		JRadioButton rbCriarNo = new JRadioButton("Criar Vértice");
		JRadioButton rbRemoverNo = new JRadioButton("Remover Vértice");
		JRadioButton rbCriarAresta = new JRadioButton("Criar Rua");
		JRadioButton rbRemoverAresta = new JRadioButton("Remover Rua");
		
		// Button Group garante que apenas um botão radio fique selecionado por vez.
		ButtonGroup bgFerramentas = new ButtonGroup();
		bgFerramentas.add(rbNavegacao);
		bgFerramentas.add(rbCriarNo);
		bgFerramentas.add(rbRemoverNo);
		bgFerramentas.add(rbCriarAresta);
		bgFerramentas.add(rbRemoverAresta);
		
		// Configura a alteração de modo no painel do mapa ao clicar nas opções.
		rbNavegacao.addActionListener(e -> painelMapa.setModo(PainelMapa.MODO_NAVEGACAO));
		rbCriarNo.addActionListener(e -> painelMapa.setModo(PainelMapa.MODO_ADD_VERTICE));
		rbRemoverNo.addActionListener(e -> painelMapa.setModo(PainelMapa.MODO_REMO_VERTICE));
		rbCriarAresta.addActionListener(e -> painelMapa.setModo(PainelMapa.MODO_ADD_ARESTA));
		rbRemoverAresta.addActionListener(e -> painelMapa.setModo(PainelMapa.MODO_REMO_ARESTA));
		
		// Sub-opção: checkbox de criação de via de sentido único.
		JCheckBox chckCriarMaoUnica = new JCheckBox("Criar Via de Mão Única");
		chckCriarMaoUnica.addActionListener(e -> painelMapa.setCriarMaoUnica(chckCriarMaoUnica.isSelected()));
		
		// Aplica um recuo de 25 pixels à esquerda para criar uma hierarquia visual da sub-opção.
		JPanel pnlRecuo = new JPanel(new FlowLayout(FlowLayout.LEFT, 25, 0));
		pnlRecuo.add(chckCriarMaoUnica);
		pnlRecuo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		
		// Forçando o alinhamento à esquerda para o BoxLayout.
		rbNavegacao.setAlignmentX(Component.LEFT_ALIGNMENT);
		rbCriarNo.setAlignmentX(Component.LEFT_ALIGNMENT);
		rbRemoverNo.setAlignmentX(Component.LEFT_ALIGNMENT);
		rbCriarAresta.setAlignmentX(Component.LEFT_ALIGNMENT);
		rbRemoverAresta.setAlignmentX(Component.LEFT_ALIGNMENT);
		pnlRecuo.setAlignmentX(Component.LEFT_ALIGNMENT);
		
		pnlFerramentas.add(rbNavegacao);
		pnlFerramentas.add(rbCriarNo);
		pnlFerramentas.add(rbRemoverNo);
		pnlFerramentas.add(rbCriarAresta);
		pnlFerramentas.add(rbRemoverAresta);
		pnlFerramentas.add(pnlRecuo);
		
		// Área de texto e relatórios relacionados ao caminho mínimo.
		btnCalcular = new JButton("Traçar menor caminho");
		btnCalcular.setEnabled(false);
		btnCalcular.setAlignmentX(Component.CENTER_ALIGNMENT);
		btnCalcular.addActionListener(e -> executarDijkstra());
		
		areaEstatisticas = new JTextArea(15, 20);
		areaEstatisticas.setEditable(false);
		JScrollPane scrollEstatisticas = new JScrollPane(areaEstatisticas);
		scrollEstatisticas.setBorder(new TitledBorder("Estatísticas e Rota"));
		
		// Botões utilitários da parte inferior do menu (desfazer ações e copiar mapa).
		JButton btnLimpar = new JButton("Desfazer tudo");
		btnLimpar.setAlignmentX(Component.CENTER_ALIGNMENT);
		btnLimpar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));	// Ocupa 100% da largura lateral.
		btnLimpar.addActionListener(e -> limparTudo());
		
		JButton btnCopiar = new JButton("Copiar imagem");
		btnCopiar.setAlignmentX(Component.CENTER_ALIGNMENT);
		btnCopiar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
		btnCopiar.addActionListener(e -> copiarMapa());
		
		// Empilhamento final ordenado dos componentes no menu lateral esquerdo.
		painelLateral.add(btnCarregar);
		painelLateral.add(Box.createRigidArea(new Dimension(0, 10)));
		painelLateral.add(pnlOpcoes);		
		painelLateral.add(Box.createRigidArea(new Dimension(0, 10)));
		painelLateral.add(pnlFerramentas);
		painelLateral.add(Box.createRigidArea(new Dimension(0, 10)));
		painelLateral.add(btnCalcular);
		painelLateral.add(Box.createRigidArea(new Dimension(0, 10)));
		painelLateral.add(scrollEstatisticas);
		painelLateral.add(Box.createRigidArea(new Dimension(0, 10)));
		painelLateral.add(btnLimpar);
		painelLateral.add(Box.createRigidArea(new Dimension (0, 5)));
		painelLateral.add(btnCopiar);
		
		// Atalho global de teclado (ctrl+c):
		// Registra o mapeamento da combinação ctrl+c diretamente no painel mestre da janela.
		this.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ctrl C"), "copiar");
		this.getRootPane().getActionMap().put("copiar", new AbstractAction() {
			@Override
			public void actionPerformed(java.awt.event.ActionEvent e) {
				copiarMapa();
			}
		
		});
		
		// Barra de status inferior.
		lblStatus = new JLabel("Carregue um mapa para começar");
		lblStatus.setPreferredSize(new Dimension(0, 25));
		lblStatus.setBorder(BorderFactory.createEtchedBorder());
		
		// Adiciona as regiões maiores ao conteiner principal.
		add(painelLateral, BorderLayout.WEST);
		add(lblStatus, BorderLayout.SOUTH);
		
		// Componente temporário para ocupar a tela até que o mapa seja carregado.
		JPanel placeholder = new JPanel();
		placeholder.add(new JLabel("Aguardando mapa..."));
		add(placeholder, BorderLayout.CENTER);
	}
	
	/**
	 * Abre o seletor de arquivos, aciona o leitor do .osm e realiza
	 * o carregamento dinâmico do painel gráfico no centro da janela principal.
	 */
	private void carregarArquivo() {
		JFileChooser fileChooser =	new JFileChooser();
		
		if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION)
		{
			// Executa a leitura assíncrona do arquivo texto do mapa.
			File arquivo = fileChooser.getSelectedFile();
			ConverteOSM conversor = new ConverteOSM();
			this.grafo = conversor.carregarMapa(arquivo.getAbsolutePath());
			
			// Inicializa o painel gráfico com o grafo preenchido.
			painelMapa = new PainelMapa(grafo);
			
			// Envolve o mapa com um scroll pane para permitir rolagem por barras laterais.
			JScrollPane scrollPane = new JScrollPane(painelMapa);	
			scrollPane.getVerticalScrollBar().setUnitIncrement(16);		// Aumenta a rolagem vertical.
			scrollPane.getHorizontalScrollBar().setUnitIncrement(16);	// Aumenta a rolagem horizontal.
			scrollPane.setWheelScrollingEnabled(false);					// Destiva o scroll para evitar conflito com o zoom.
			
			// Substitui o painel antigo (placeholder) pelo novo mapa.
			BorderLayout layout = (BorderLayout) getContentPane().getLayout();
			Component centroAntigo = layout.getLayoutComponent(BorderLayout.CENTER);
			
			if (centroAntigo != null) {
				remove(centroAntigo);
			}
			
			add(scrollPane, BorderLayout.CENTER);
			
			/*
			 * Padrão Observer: envia uma função para dentro do painelMapa. Toda vez que o usuário
			 * clicar em um vértice na tela, o painel executa o trecho abaixo, fazendo comm que a janela externa 
			 * atualize automaticamente. 
			 */
			painelMapa.mudarSelecao = () -> {
				atualizarStatus();
				// Habilita o botâo de cálculo apenas se houver origem e destino selecionados.
				btnCalcular.setEnabled(painelMapa.getOrigem() != null && painelMapa.getDestino() != null);
			};
			
			// Recalcula as dimensões da janela e redesenha os pixels.
			revalidate();
			repaint();
			
			lblStatus.setText("Mapa carregado. Selecione uma origem (LMB) e um destino (RMB) no mapa. Arraste apertando o Scroll.");
		}
	}
	
	/**
	 * Atualiza o texto informativo da barra de status inferior, exibindo
	 * os IDs dos vértices marcados como origem e destino.
	 */
	private void atualizarStatus() {
		String orig = (painelMapa.getOrigem() == null) ? "?" : painelMapa.getOrigem().toString();
		String dest = (painelMapa.getDestino() == null) ? "?" : painelMapa.getDestino().toString();
		lblStatus.setText("Origem: " + orig + " | Destino: " + dest);
	}
	
	/**
	 * Inicia a execução do algoritmo de Dijkstra, coleta as estatísticas de tempo, vértices visitados e
	 * Constrói o relatório formatado em string na caixa de texto lateral.
	 */
	private void executarDijkstra() {
		Dijkstra busca = new Dijkstra();
		ResultadoDijkstra res = busca.menorCaminho(grafo, painelMapa.getOrigem(), painelMapa.getDestino());
		
		if (res.caminho.isEmpty()) 
		{
			areaEstatisticas.setText("Não foi possível encontrar um caminho entre esses pontos!");
		}
		else
		{
			// Informa ao painel qual é a melhor rota, que será pintada de vermelho.
			painelMapa.setCaminhoDijkstra(res.caminho);
			
			// Coletando as estatísticas
			int totVertices = grafo.getCoordenadas().size();
			
			// Calcula o total de arestas, passando por cada lista de arestas.
			int totArestas = 0;
			for (List<Aresta> lista : grafo.getListaAdjacencia().values()) {
				totArestas += lista.size();
			}
			
			Map <Integer, Ponto> coords = grafo.getCoordenadas();
			
			// Montando o StringBuilder conforme os requisitos visuais.
			StringBuilder sb = new StringBuilder();
			sb.append("ESTATÍSTICAS\n");
			sb.append("Total de vértices: ").append(totVertices).append("\n");
			sb.append("Total de arestas : ").append(totArestas).append("\n\n");
			
			sb.append("Distância: ").append(res.custoTotal).append(" metros\n");
			sb.append("Nós visitados: ").append(res.nosVisitados).append(" nós\n");
			sb.append("Tempo: ").append(res.tempoProcessamento).append(" ms\n\n");
			
			sb.append("MENOR CAMINHO\n");
			for (Integer node : res.caminho) {
				Ponto p = coords.get(node);
				
				if (p != null) {
					// Formata com duas casas decimais fixas (coordenadas UTM).
					sb.append(node)
					.append(" (")
					.append(String.format("%.2f", p.x))
					.append(", ")
					.append(String.format("%.2f", p.y))
					.append(")\n");
				}
			}
			
			areaEstatisticas.setText(sb.toString());
			areaEstatisticas.setCaretPosition(0);	// Força a barra de rolagem a começar no topo.
		}
	}
	
	/**
	 * Limpa as marcações temporárias do mapa, desmarca caminhos, esvazia o relatório lateral
	 * e desabilita o botão de execução.
	 */
	private void limparTudo() {
		if (painelMapa != null) 
		{
			painelMapa.limparCaminho();
			areaEstatisticas.setText("");
			atualizarStatus();
			btnCalcular.setEnabled(false);
		}
	}
	
	/**
	 * Tira uma cópia em imagem matricial do buffer gráfico atual do mapa e manda
	 * para a área de transferência do sistema operacional.
	 */
	private void copiarMapa() {
		if (painelMapa == null) {
			JOptionPane.showMessageDialog(this, "Nenhum mapa carregado!", "Aviso", JOptionPane.WARNING_MESSAGE);
			return;
		}
		
		try
		{
			// Cria uma tela em memória (buffer) em branco com as dimensões do mapa.
			BufferedImage imagem = new BufferedImage(painelMapa.getWidth(), painelMapa.getHeight(), BufferedImage.TYPE_INT_RGB);
			Graphics2D g2d = imagem.createGraphics();
			
			// O painelMapa pinta a imagem dentro do buffer.
			painelMapa.paint(g2d);
			g2d.dispose();	// Libera os recursos de vídeo associados à pintura temporária. 
			
			// Empacota a imagem gerada no formato aceito pelo sistema operacional (Transferable).
			selecionarImagem selecao = new selecionarImagem(imagem);
			Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
			clipboard.setContents(selecao, null);	// Faz a injeção da memória no ctrl+v do SO.
			
			JOptionPane.showMessageDialog(this, "Mapa copiado para área de transferência!", "Sucesso", JOptionPane.INFORMATION_MESSAGE);
		}
		catch (Exception e)
		{
			JOptionPane.showMessageDialog(this, "Erro tentar copiar o mapa.", "Erro", JOptionPane.ERROR_MESSAGE);
		}
	}
	
	/**
	 * Classe interna e estática que serve como wrapper de dados. Implementa a interface
	 * {@link Transferable} para ensinar o SO a decodificar o fluxo de bytes de memória do
	 * Java como uma imagem válida no ctrl+v.
	 */
	private static class selecionarImagem implements Transferable {
		private Image imagem;
		
		/**
		 * Construtor do empacotador de imagem.
		 * 
		 * @param imagem A imagem a ser encapsulada.
		 */
		public selecionarImagem(Image imagem) {this.imagem = imagem;}
		
		/**Define os tipos de dados que a classe sabe trafegar ("sabores" de imagem).*/
		public DataFlavor[] getTransferDataFlavors() {return new DataFlavor[] {DataFlavor.imageFlavor};}
		
		// Checa se o "sabor" de dados solicitado é suportado pelo empacotador.
		public boolean isDataFlavorSupported(DataFlavor flavor) {return DataFlavor.imageFlavor.equals(flavor);}
		
		/** Desempacota e entrega o objeto de imagem real na memória do SO.*/
		public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
			if (!DataFlavor.imageFlavor.equals(flavor)) throw new UnsupportedFlavorException(flavor);
			return imagem;
		}
	}
	
	/**
	 * Entrada principal da aplicação (abertura do software).
	 * Configura o "Look and Feel" estético do SO e inicia a execução inicial 
	 * para a Thread correta de desenho de interfaces do Java.
	 * 
	 * @param args Argumentos da linha de comando (não utilizado).
	 */
	public static void main(String[] args) {
		try {UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());} catch (Exception e) {};
		
		SwingUtilities.invokeLater(() -> {
			new JanelaPrincipal().setVisible(true);
		});
	}
}
