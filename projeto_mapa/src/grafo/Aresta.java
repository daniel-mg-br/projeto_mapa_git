package grafo;

/**
 * Representa uma aresta (rua ou conexão) no grafo.
 * Armazena apenas o nó de destino e o custo da travessia, uma vez que o nó de origem
 * já é implícito pela estrutura da Lista de Adjacência.
 */
public class Aresta {
	/**O identificador do vértice de destino (onde a aresta chega).*/
	public int destino;
	
	/**O custo para percorrer a aresta (distância em metros).*/
	public int peso;
	
	/**
	 * Construtor para inicializar uma nova aresta no grafo.
	 * 
	 * @param destino O id do vértice para o qual a aresta aponta;
	 * @param peso O custo de travessia da aresta (distância).
	 */
	public Aresta(int destino, int peso) {
		this.destino = destino;
		this.peso = peso;
	}
}
