package dijkstra;

/**
 * Classe auxiliar usad pela Fila de Prioridade	do Dijkstra.
 * Ela "empacota" um vértice e a menor distância conhecida até ele no momento,
 * permitindo que a fila entregue o nó mais próximo primeiro.
 */
public class NoDistancia implements Comparable <NoDistancia>{
	/** ID do vértice.*/
	int vertice;
	
	/** A menor distância acumulada desde a origem até o vértice.*/
	int distancia;
	
	/**
	 * Construtor do nó de distânica.
	 * 
	 * @param vertice O ID do vértice;
	 * @param distancia A distância acumulada até o vértice.
	 */
	public NoDistancia(int vertice, int distancia) {
		this.vertice = vertice;
		this.distancia = distancia;
	}
	
	/**
	 * "Ensina" à Fila de Prioridade como comparar dois vértices para definir qual tem prioridade.
	 * Usa o Integer.compare para evitar overflow
	 */
	@Override
	public int compareTo(NoDistancia outroNo) {
		return Integer.compare(this.distancia, outroNo.distancia);
	}
}
