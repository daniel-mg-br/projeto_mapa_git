package grafo;
import java.util.*;

/**
 * Estrutura principal dos dados do mapa, implementada com o conceito de Lista (ou Mapa) de Adjacência.
 * Responsável por gerenciar os vértices (cruzamentos), arestas (ruas) e o mapeamento
 * espacial de cada nó para sua respectiva coordenadas.
 */
public class ListaAdjacencia {
	/**
	 * Dicionário (Mapa) principal do grafo. A chave é o ID do vértice e
	 * o valor é uma Lista contendo as arestas que saem dele (vizinhos).
	 */
	private Map <Integer, List<Aresta>> listaAdjacencia;
	
	/** Dicionário que mapeia o ID dos vértices para sua coordenada (Ponto) no mapa.*/
	private Map <Integer, Ponto> coordenadas;
	
	/** Construtor padrão. Inicializa as estruturas de dados vazias para o grafo.*/
	public ListaAdjacencia() {
		this.listaAdjacencia = new HashMap<>();
		this.coordenadas = new HashMap<>();
	}
	
	/**
	 * Retorna a estrutura completa de conexões do grafo.
	 * 
	 * @return Um Map (Dicionário) contendo todos os vértices e suas respectivas listas de arestas.
	 */
	public Map <Integer, List <Aresta>> getListaAdjacencia() {
		return this.listaAdjacencia;
	}
	
	/**
	 * Retorna a estrutura que vincula os vértices às suas posições físicas.
	 * 
	 * @return Um Map contendo os IDs dos vértices e seus objetos Ponto (x, y).
	 */
	public Map <Integer, Ponto> getCoordenadas() {
		return this.coordenadas;
	}
	
	/**
	 * Adiciona um novo vértice isolado no grafo, caso ainda não exista.
	 * 
	 * @param vertice O ID do único do novo vértice.
	 */
	public void adicionarVertice(int vertice) {
		listaAdjacencia.putIfAbsent(vertice, new ArrayList<>());
	}
	
	/**
	 * Vincula uma coordenada espacial a um vértice específico.
	 * 
	 * @param vertice O identificador do vértice;
	 * @param ponto O objeto Ponto com as coordenadas X e Y.
	 */
	public void adicionarCoordenada(int vertice, Ponto ponto) {
		this.coordenadas.put(vertice, ponto);
	}
	
	/**
	 * Cria uma nova aresta (conexão) entre dois vértices no grafo.
	 * Garante a criação prévia dos vértices de origem e destino, se necessário.
	 * 
	 * @param origem O ID do vértice de onde a aresta sai;
	 * @param destino O ID do vértice onde a aresta chega;
	 * @param peso O custo de travessia (distância física) desta aresta;
	 * @param maoDupla Flag que, se verdadeira, cria uma aresta nos dois sentidos (origem -> destino e destino -> origem).			
	 */
	public void adicionarAresta(int origem, int destino, int peso, boolean maoDupla) {
		adicionarVertice(origem);
		adicionarVertice(destino);
			
		listaAdjacencia.get(origem).add(new Aresta(destino, peso));
		
		if (maoDupla) {
			listaAdjacencia.get(destino).add(new Aresta(origem, peso));
		}
	}
	
	/**
	 * Remove a conexão direta (rua de mão única) partindo de uma origem para um destino.
	 * 
	 * @param origem O vértice de partida;
	 * @param destino O vértice de chegada da aresta a ser apagada.
	 */
	public void removerAresta(int origem, int destino) {
		if (listaAdjacencia.containsKey(origem)) {
			listaAdjacencia.get(origem).removeIf(aresta -> aresta.destino == destino);
		}
	}
	
	/**
	 * Exclui um vértice completamente do grafo.
	 * Realiza uma varredura para apagar todas as arestas de outros vértices 
	 * que apontam para o vértice excluído, evitando referências "fantasma".
	 * 
	 * @param vertice O ID do vértice a ser removido.
	 */
	public void removerVertice(int vertice) {
		for (List <Aresta> arestas : listaAdjacencia.values()) {
			arestas.removeIf(aresta -> aresta.destino == vertice);
		}
		
		listaAdjacencia.remove(vertice);
	}
}