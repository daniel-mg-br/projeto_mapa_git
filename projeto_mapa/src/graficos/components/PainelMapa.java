	package graficos.components;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import grafo.*;

/**
 * Componente visual central do sistema.
 * Funciona como um "Canvas" interativo onde o grafo é desenhado.
 * Gerencia o zoom, o arraste, os cliques do mouse para navegação e edição e
 * converte as coordenadas UTM para pixels na tela.
 */
@SuppressWarnings("serial")
public class PainelMapa extends JPanel {
	/** Referência ao grafo contendo toda a estrutura do mapa carregado.*/
	private ListaAdjacencia grafo;
	
	/** Lista de vértices que formam o menor caminho calculado pelo Dijkstra.*/
	private List <Integer> caminhoDijkstra;
	
	/** Limites extremos das coordenadas do mapa. Usados para calcular o tamanho da área usada para desenhar.*/
	private double minX, maxX, minY, maxY;
	
	/** Escala aplicada no momento da pintura.*/
	private double escala = 1.0;
	
	/** Escala teórica controlada pelo scroll do mouse (zoom).*/
	private double escalaManual = 0.3;
	
	/** Espaço em pixels deixado em branco nas bordas do painel.*/
	private int margem = 50;
	
	/** Ponto na tela onde o usuário apertou o scroll para arrastar.*/
	private Point pontoArrasto = null;
	
	/**Constantes que definem qual ferramenta do mouse está ativa no momento.*/
	public static final int MODO_NAVEGACAO = 0;
	public static final int MODO_ADD_VERTICE = 1;
	public static final int MODO_REMO_VERTICE = 2;
	public static final int MODO_ADD_ARESTA = 3;
	public static final int MODO_REMO_ARESTA = 4;
	
	/** Guarda o ID do primeiro vértice clicado quando se cria uma nova rua (liga A -> B).*/
	private Integer verticeOrigemAresta = null;
	
	/** Define se as novas ruas criadas são de mão única ou não.*/
	private boolean criarMaoUnica = false;
	
	/**
	 * Altera a "regra de trânsito" para criação de novas ruas.
	 * 
	 * @param b Boolean para alterar a condição da rua.
	 */
	public void setCriarMaoUnica (boolean b) {
		this.criarMaoUnica = b;
	}
	
	/** Estado atual da ferramenta do mouse, por padrão é o modo de navegação.*/
	private int modoAtual = MODO_NAVEGACAO;
	
	/**
	 * Altera a ferramenta ativa do mouse.
	 * 
	 * @param modo A constante correspondente à ferramenta.
	 */
	public void setModo(int modo) {
		this.modoAtual = modo;	
		this.verticeOrigemAresta = null;
		repaint();
	}
	
	/** Variáveis visuais da interface (toggles).*/
	private boolean plotarVertices = false;
	private boolean numerarVertices = false;
	private boolean rotularArestas = false;
	private boolean negritarVertices = false;
	private boolean negritarArestas = false;
	private boolean destacarMaoUnica = false;
	
	/** Variáveis do algoritmo: IDs dos vértices marcados pelo usuário como início e fim da rota.*/
	private Integer origemSelecionada = null;
	private Integer destinoSelecionado = null;
	
	/**
	 * Gatilho executável.
	 * Funciona como o padrão Observer, avisando a JanelaPrincipal que o usuário clicou em algo
	 * e ela precisa atualizar os textos e botões.
	 */
	public Runnable mudarSelecao;
	
	/**
	 * Construtor do painel.
	 * 
	 * @param grafo O mapa base que será desenhado.
	 */
	public PainelMapa(ListaAdjacencia grafo) {
		this.grafo = grafo;
		calcularLimites();			// Descobre as dimensões máximas do mapa
		configurarMouseListener();	// Prepara os cliques e arrastos
		configurarZoomListener();	// Prepara o scroll do mouse
		this.setBackground(Color.WHITE);
	}
	
	/**
	 * Concentra toda a lógica de cliques e arraste do mouse no painel.
	 * O comportamento muda dependendo do "modo atual".
	 */
	private void configurarMouseListener() {
		
		MouseAdapter mouseAdapter = new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (grafo == null || grafo.getCoordenadas().isEmpty()) return;
				
				// Modo para selecionar origem e destino para o menor caminho.
				if (modoAtual == MODO_NAVEGACAO) 
				{
					int clickX = e.getX();
					int clickY = e.getY();
					Integer noMaisProximo = null;
					double menorDistancia = 15.0;	// Tolerância de erro de clique.	
					
					// Varre todos os vértices do mapa para conferir se o usuário clicou em cima de algum.
					for (Map.Entry<Integer, Ponto> entry : grafo.getCoordenadas().entrySet()) {
						int px = converterX(entry.getValue().x);
						int py = converterY(entry.getValue().y);
						
						// Teorema de Pitágoras para achar a distância real entre o clique e o vértice.
						double dist = Math.hypot(px - clickX, py - clickY);
						
						if (dist < menorDistancia) {
							menorDistancia = dist;
							noMaisProximo = entry.getKey();
						}
					}
					
					// Se acertou o nó, marca a origem (botão esquerdo) ou destino (botão direito).
					if (noMaisProximo != null) {
						if (SwingUtilities.isLeftMouseButton(e))
						{
							origemSelecionada = noMaisProximo;
						}
						else if (SwingUtilities.isRightMouseButton(e))
						{
							destinoSelecionado = noMaisProximo;
						}
						
						repaint();
						if (mudarSelecao != null) mudarSelecao.run(); // Avisa a JanelaPrincipal.
					}
				}
				
				// Modo para criar vértices
				else if (modoAtual == MODO_ADD_VERTICE)
				{
					if (SwingUtilities.isLeftMouseButton(e)) {
						// Transforma o pixel da tela de volta em coordenada UTM.
						double utmX = ((e.getX() - margem) / escala) + minX;
						double utmY = ((getHeight() - e.getY() - margem) / escala) + minY;
						
						// Busca dinâmica pelo maior ID existente para criar o próximo sequencial sem colisão.
						int novoId = 0;
						for (Integer id : grafo.getCoordenadas().keySet()) {
							if (id > novoId) novoId = id;
						}
						
						novoId++;
						
						grafo.adicionarVertice(novoId);
						grafo.adicionarCoordenada(novoId, new Ponto(utmX, utmY));
						repaint();
					}
				}
				
				// Modo para remover vértices.
				else if (modoAtual == MODO_REMO_VERTICE)
				{
					if (SwingUtilities.isLeftMouseButton(e)) {
						int clickX = e.getX();
						int clickY = e.getY();
						Integer noRemover = null;
						double menorDistancia = 15.0;
						
						// Igualmente, acha o nó mais próximo do clique.
						for (Map.Entry<Integer, Ponto> entry : grafo.getCoordenadas().entrySet()) {
							int px = converterX(entry.getValue().x);
							int py = converterY(entry.getValue().y);
							double dist = Math.hypot(px - clickX, py - clickY);
							
							if (dist < menorDistancia) {
								menorDistancia = dist;
								noRemover = entry.getKey();
							}
						}
						
						if (noRemover != null) {
							// Proteção visual: desmarca o nó caso seja a origem/destino atual.
							if (noRemover.equals(origemSelecionada)) origemSelecionada = null;
							if (noRemover.equals(destinoSelecionado)) destinoSelecionado = null;
							if (caminhoDijkstra != null && caminhoDijkstra.contains(noRemover)) {
								caminhoDijkstra = null;
							}
							
							// Proteção estrutural: apaga todas as arestas que chegam nesse vértice.
							Map <Integer, List <Aresta>> adj = grafo.getListaAdjacencia();
							
							final int idAlvo = noRemover;
							for (List <Aresta> arestas : adj.values()) {
								arestas.removeIf(a -> a.destino == idAlvo);
							}
							
							grafo.removerVertice(noRemover); // Apaga as arestas que saem dele.
							grafo.getCoordenadas().remove(noRemover);
							repaint();
							if (mudarSelecao != null) mudarSelecao.run();
						}
					}
				}
				
				// Modo para criar e remover arestas.
				else if (modoAtual == MODO_ADD_ARESTA || modoAtual == MODO_REMO_ARESTA) 
				{
					if (SwingUtilities.isLeftMouseButton(e)) {
						int clickX = e.getX();
						int clickY = e.getY();
						Integer noClicado = null;
						double menorDistancia = 15.0;
						
						// Mesma lógica de verificação de clique do usuário.
						for (Map.Entry <Integer, Ponto> entry : grafo.getCoordenadas().entrySet()) {
							int px = converterX(entry.getValue().x);
							int py = converterY(entry.getValue().y);
							
							if (Math.hypot(px - clickX, py - clickY) < menorDistancia) {
								menorDistancia = Math.hypot(px - clickX, py - clickY);
								noClicado = entry.getKey();
							}
						}
						
						// Sistema de dois cliques: origem -> destino.
						if (noClicado != null) {
							if (verticeOrigemAresta == null)
							{
								// Primeiro: salva o nó e espera o próximo.
								verticeOrigemAresta = noClicado;
							}
							else if (!verticeOrigemAresta.equals(noClicado)) 
							{
								// Segundo: salva em um nó diferente e executa a ação.
								if (modoAtual == MODO_ADD_ARESTA) 
								{
									Ponto p1 = grafo.getCoordenadas().get(verticeOrigemAresta);
									Ponto p2 = grafo.getCoordenadas().get(noClicado);
									
									// Distância em metros será o custo automático da rua.
									int peso = (int) Math.hypot(p2.x - p1.x, p2.y - p1.y);
									boolean maoDupla = !criarMaoUnica;
									grafo.adicionarAresta(verticeOrigemAresta, noClicado, peso, maoDupla);
								}
								else if (modoAtual == MODO_REMO_ARESTA)
								{
									// Remove a rua no sentido A -> B.
									List <Aresta> arestasIda = grafo.getListaAdjacencia().get(verticeOrigemAresta);
									final int idDestino = noClicado;
									if (arestasIda != null) arestasIda.removeIf(a -> a.destino == idDestino);
									
									// Remove a rua no sentido B -> A (caso fosse mão dupla).
									List <Aresta> arestasVolta = grafo.getListaAdjacencia().get(noClicado);
									final int idOrigem = verticeOrigemAresta;
									if (arestasVolta != null) arestasVolta.removeIf(a -> a.destino == idOrigem);
								}
								
								verticeOrigemAresta = null;	// Açao concluída, reseta para o próximo desenho.
							}
							else
							{
								verticeOrigemAresta = null;	// Caso o usuário clique no mesmo nó duas vezes.
							}
							repaint();
							if (mudarSelecao != null) mudarSelecao.run(); // Destiva o botão de calcular rota.
						}
					}
				}
			}
			
			// Lógica para o arraste de tela com o mouse.
			@Override
			public void mousePressed(MouseEvent e) {
				if (SwingUtilities.isMiddleMouseButton(e)) {
					pontoArrasto = e.getPoint();	// Grava a coordenada inicial do clique.
				}
			}
		
			@Override
			public void mouseReleased(MouseEvent e) {
				if (SwingUtilities.isMiddleMouseButton(e)) {
					pontoArrasto = null;	// Para de arrastar quando solta o scroll.
				}
			}
			
			@Override
			public void mouseDragged(MouseEvent e) {
				if (pontoArrasto != null) {
					// Pega a viewport do ScrollPane onde o painel está contido.
					JViewport viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, PainelMapa.this);
					
					if (viewport != null) {
						// Calcula a distância do movimento e aplica essa diferença	direta nas barras de rolagem.
						int deltaX = pontoArrasto.x - e.getX();
						int deltaY = pontoArrasto.y - e.getY();
						
						Point viewPos = viewport.getViewPosition();
						
						int novoX = Math.max(0, viewPos.x + deltaX);
						int novoY = Math.max(0, viewPos.y + deltaY);
						
						viewport.setViewPosition(new Point(novoX, novoY));
					}
				}
			}
		};
		
		addMouseListener(mouseAdapter);
		addMouseMotionListener(mouseAdapter);	// Necessário para ouvir o evento Dragged.
	}
	
	/**
	 * Configura o zoom usando o scroll do mouse.
	 * Aplica a matemática para dar o zoom na direção do cursor.
	 */
	private void configurarZoomListener() {
		addMouseWheelListener (e -> {
			double fatorZoom = (e.getWheelRotation() < 0) ? 1.1 : (1/1.1); // 10% para mais ou para menos.
			double novaEscala = escalaManual * fatorZoom;
			
			// Limites para o zoom não travar a memória.
			if (novaEscala < 0.05) novaEscala = 0.05;
			if (novaEscala > 10.0) novaEscala = 10.0;
			
			double fatorReal = novaEscala / escalaManual;
			escalaManual = novaEscala;
			
			JViewport viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, this);
			
			if (viewport != null) {
				Point viewPos = viewport.getViewPosition();
				int mouseX = e.getX();
				int mouseY = e.getY();
				
				// Calcula onde as barras de rolagem devem parar para manter o mouse no mesmo lugar geográfico.
				int novoViewX = (int) (viewPos.x + (mouseX - margem) * (fatorReal - 1));
				int novoViewY = (int) (viewPos.y + (mouseY - margem) * (fatorReal - 1));
				
				revalidate();	// Recalcula o tamanho do painel.
				repaint();	 	// Redesenha os gráficos.
				
				SwingUtilities.invokeLater(() -> {
					int maxScrollX = Math.max(0, novoViewX);
					int maxScrollY = Math.max(0, novoViewY);
					viewport.setViewPosition(new Point(maxScrollX, maxScrollY));
				});
			}
		});
	}
	
	// Getters e Setters básicos para os toggles.
	public void setPlotarVertices(boolean b) {this.plotarVertices = b; repaint();}
	public void setNumerarVertices(boolean b) {this.numerarVertices = b; repaint();}
	public void setRotularArestas(boolean b) {this.rotularArestas = b; repaint();}
	public void setNegritarVertices(boolean b) {this.negritarVertices = b; repaint();}
	public void setNegritarArestas(boolean b) {this.negritarArestas = b; repaint();}
	public void setDestacarMaoUnica(boolean b) {this.destacarMaoUnica = b; repaint();}
	
	public Integer getOrigem() {return origemSelecionada;}
	public Integer getDestino() {return destinoSelecionado;}
	
	/** Define o menor caminho a ser destacado em vermelho.*/
	public void setCaminhoDijkstra(List <Integer> caminho) {this.caminhoDijkstra = caminho; repaint();}
	
	/**
	 * Limpa a seleção do usuário e apaga a rota visualizada.
	 */
	public void limparCaminho() {
		this.origemSelecionada = null;
		this.destinoSelecionado = null;
		this.caminhoDijkstra = null;
		repaint();
	}
	
	/**
	 * Calcula os limites de todo o mapa, varrendo todas as coordenadas para
	 *  encontrar as bordas extremas do desenho.
	 */
	private void calcularLimites() {
		Map <Integer, Ponto> coords = grafo.getCoordenadas();
		if (coords.isEmpty()) return;
		
		minX = minY = Double.MAX_VALUE;
		maxX = maxY = Double.MIN_VALUE;
		
		for (Ponto p : coords.values()) {
			if (p.x < minX) minX = p.x;
			if (p.x > maxX) maxX = p.x;
			if (p.y < minY) minY = p.y;
			if (p.y > maxY) maxY = p.y;
		}
	}
	
	/**
	 * Entrega ao ScrollPane qual o tamanho da tela que será desenhada, baseado na escala do zoom.
	 */
	@Override 
	public Dimension getPreferredSize() {
		if (grafo == null || grafo.getCoordenadas().isEmpty()) {
			return new Dimension(800, 600);
		}
		
		int largura = (int) ((maxX - minX) * escalaManual) + (2 * margem);
		int altura = (int) ((maxY - minY) * escalaManual) + (2 * margem);
		return new Dimension(largura, altura);
	}
	
	/**
	 * O núcleo do painel: Método chamado pelo Java sempre que a tela precisa ser redesenhada.
	 * A ordem de desenho importa: arestas primeiro, vértices por cima.
	 */
	@Override protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g;
		
		// Ativa o anti-aliasing para que as diagonais não fiquem serrilhadas.
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		
		if (grafo == null || grafo.getCoordenadas().isEmpty()) return;
		
		this.escala = escalaManual;
		
		desenharArestas(g2);
		
		if (caminhoDijkstra != null && !caminhoDijkstra.isEmpty()) {
			desenharCaminho(g2);
		}
		
		desenharVertices(g2);
	}
	
	/**
	 * Desenha todas as ruas conectando os vértices.
	 * 
	 * @param g2 Objeto Graphics2D para desenhar as linhas das arestas.
	 */
	private void desenharArestas(Graphics2D g2) {
		Map <Integer, List <Aresta>> adj = grafo.getListaAdjacencia();
		Map <Integer, Ponto> coords = grafo.getCoordenadas();
		
		for (Integer u : adj.keySet()) {
			for (Aresta a : adj.get(u)) {
				Ponto p1 = coords.get(u);
				Ponto p2 = coords.get(a.destino);
				
				int x1 = converterX(p1.x);
                int y1 = converterY(p1.y);
                int x2 = converterX(p2.x);
                int y2 = converterY(p2.y);

                boolean maoDupla = false;
                
                // Varredura para descobrir se existe uma rua voltando (mão dupla).
                if (adj.containsKey(a.destino)) {
                	for (Aresta volta : adj.get(a.destino)) {
                		if (volta.destino == u) {
                			maoDupla = true;
                			break;
                		}
                	}
                }
                
                /**
                 * Série de verificações dos toggles:
                 * 1) Se a rua é de mão dupla ou o destaque de mão única está desativado, desenha a linha azul;
                 * 2) Senão, desenha a linha magenta;
                 * 3) Se as arestas estão rotuladas, desenha seu peso acima da linha.
                 */
                if (maoDupla || !destacarMaoUnica) {
                	g2.setColor(Color.BLUE);
                	g2.setStroke(new BasicStroke(negritarArestas ? 2.0f : 0.3f));
                	g2.drawLine(x1, y1, x2, y2);
                } else {
                	g2.setColor(Color.MAGENTA);
                	g2.setStroke(new BasicStroke(negritarArestas ? 2.5f : 1.0f));
                	g2.drawLine(x1, y1, x2, y2);
                	desenharSeta(g2, x1, y1, x2, y2);	// Adiciona a flecha da direção da rua.
                }
                
                if (rotularArestas) {
                	int meioX = (x1 + x2) / 2;
                	int meioY = (y1 + y2) / 2;
                	
                	g2.setColor(Color.BLACK);
                	desenharTextoComFundo(g2, String.valueOf(a.peso), meioX, meioY);	
                }
			}
		}
	}
	
	/*
	 * Desenha uma pequena seta na ponta da linha usando trigonometria
	 */
	private void desenharSeta(Graphics2D g2, int x1, int y1, int x2, int y2) {
		int midX = (x1 + x2) / 2;
		int midY = (y1 + y2) / 2;
		
		double angulo = Math.atan2(y2 - y1, x2 - x1);
		int tamanhoSeta = 8;
		
		int xSeta1 = (int) (midX - tamanhoSeta * Math.cos(angulo - Math.PI / 6));
		int ySeta1 = (int) (midY - tamanhoSeta * Math.sin(angulo - Math.PI / 6));
		
		int xSeta2 = (int) (midX - tamanhoSeta * Math.cos(angulo + Math.PI / 6));
		int ySeta2 = (int) (midY - tamanhoSeta * Math.sin(angulo + Math.PI / 6));
		
		g2.drawLine(midX, midY, xSeta1, ySeta1);
		g2.drawLine(midX, midY, xSeta2, ySeta2);
	}
	
	/**
	 * Sobrepõe a rota do Dijkstra no mapa, desenhando a linha vermelha mais grossa.
	 * 
	 * @param g2 Objeto Graphics2D para desenhar elementos bidimensionais.
	 */
	private void desenharCaminho(Graphics2D g2) {
		g2.setColor(Color.RED);
		g2.setStroke(new BasicStroke(3));
		
		Map <Integer, Ponto> coords = grafo.getCoordenadas();
		
		for (int i = 0; i < caminhoDijkstra.size() - 1; i++) {
			int u = caminhoDijkstra.get(i);
			int v = caminhoDijkstra.get(i+1);
			
			Ponto p1 = coords.get(u);
			Ponto p2 = coords.get(v);
			
			if (p1 != null && p2 != null) {
				int x1 = converterX(p1.x);
				int y1 = converterY(p1.y);
				int x2 = converterX(p2.x);
				int y2 = converterY(p2.y);
				
				g2.drawLine(x1, y1, x2, y2);
			}
		}
	}
	
	/**
	 * Desenha os pontos (cruzamentos) no mapa com diferentes cores dependendo de seu estado.
	 * 
	 * @param g2 Objeto Graphics2D para desenhar os vértices.
	 */
	private void desenharVertices(Graphics2D g2) {
		Map <Integer, Ponto> coords = grafo.getCoordenadas();
		int raio = negritarVertices ? 4 : 2;
		
		for (Map.Entry<Integer, Ponto> entry : coords.entrySet()) {
			Integer id = entry.getKey();
			int x = converterX(entry.getValue().x);
			int y = converterY(entry.getValue().y);
			
			// Se o usuário está na criação de uma nova aresta, pinta o vértice de ciano.
			if (id.equals(verticeOrigemAresta)) {
				g2.setColor(Color.CYAN);
				g2.fillOval(x-6, y-6, 12, 12);
			}
			
			// A origem do caminho é pintada de verde.
			else if (id.equals(origemSelecionada)) 
			{
				g2.setColor(Color.GREEN);
				g2.fillOval(x-5, y-5, 10, 10);
			}
			
			// O destino do caminho é pintado de laranja.
			else if (id.equals(destinoSelecionado))
			{
				g2.setColor(Color.ORANGE);
				g2.fillOval(x-5, y-5, 10, 10);
			}
			
			// Os vértices são destacados com a cor cinza.
			else if (plotarVertices) {
				g2.setColor(Color.GRAY);
				g2.fillOval(x-raio, y-raio, raio*2, raio*2);
			}
			
			// Desenha o ID do vértice.
			if (numerarVertices) {
				g2.setColor(Color.BLACK);
				desenharTextoComFundo(g2, String.valueOf(id), x+8, y-8);
			}
		}
	}
	
	/*
	 * Converte a coordenada X (easting) matemática para o X da tela (pixels).
	 * Adiciona a margem e aplica o zoom.
	 */
	private int converterX(double utmX) {
		return (int) ((utmX - minX) * escala) + margem;
	}
	
	/*
	 * Converte a coordenada Y matemática para o Y da tela.
	 * Inversão: no monitor do computador, o Y cresce para baixo, ou seja, (0,0) é o topo esquerdo. 
	 * Então, usa-se getHeight() - Y
	 */
	private int converterY(double utmY) {
		return (int) (getHeight() - ((utmY - minY) * escala)) - margem;
	}
	
	/*
	 * Ferramenta auxiliar de pintura de texto.
	 * Desenha um quadrado levemente transparente por trás do número, para que
	 * a linha azul da rua não atrapalhe a visualização do ID ou peso. 
	 */
	private void desenharTextoComFundo(Graphics2D g2, String texto, int x, int y) {
		Font fonteAntiga = g2.getFont();
		g2.setFont(new Font("SansSerif", Font.BOLD, 10)); // Fonte menor e limpa
		
		FontMetrics fm = g2.getFontMetrics();
		int padding = 2;	// Padding da caixa branca.
		int largura = fm.stringWidth(texto);
		int altura = fm.getHeight();
		int ascent = fm.getAscent();	// Distância do topo até a linha de base do número.
		
		Color corAntiga = g2.getColor();
		
		// Desenha o fundo branco.
		g2.setColor(new Color(255, 255, 255, 210));
		g2.fillRect(x - padding, y - ascent - padding, largura + (padding*2), altura + (padding*2));
		
		// Desenha o texto cinza escuro por cima.
		g2.setColor(Color.DARK_GRAY);
		g2.drawString(texto, x, y);
		
		// Devolve as configurações de cor/fonte para serem usados em outras seções.
		g2.setColor(corAntiga);
		g2.setFont(fonteAntiga);
	}
}