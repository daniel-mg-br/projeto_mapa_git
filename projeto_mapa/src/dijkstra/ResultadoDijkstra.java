package dijkstra;
import java.util.*;

/**
 * Objeto para transferir os dados referentes ao Algoritmo de Dijkstra,
 * encapsulando todos os resultados gerados após a execução.
 */
public class ResultadoDijkstra {
	/** Lista ordenada com os IDs dos vértices que formam o menor caminho da origem ao destino.*/
	public List <Integer> caminho;
	
	/** A distância total (soma dos pesos) do caminho percorrido.*/
	public int custoTotal;
	
	/** A quantidade de vértices que o algoritmo visitou para encontrar o destino.*/
	public int nosVisitados;
	
	/** O tempo em milissegundos que o algoritmo leva para concluir o cálculo.*/
	public long tempoProcessamento;
	
	/**
	 * Construtor para inicializar os resultados da busca
	 * 
	 * @param caminho A lista de IDs representando a rota;
	 * @param custo O peso total da rota;
	 * @param visitados Número de nós analisados;
	 * @param tempo Tempo de execução em milissegundos.
	 */
	public ResultadoDijkstra(List<Integer> caminho, int custo, int visitados, long tempo) {
		this.caminho = caminho;
		this.custoTotal = custo;
		this.nosVisitados = visitados;
		this.tempoProcessamento = tempo;
	}
}
