package dijkstra;
import java.util.*;
import grafo.*;

/**
 * Classe responsável por implementar o algoritmo de caminho mínimo de Dijkstra.
 * Encontra a rota mais curta entre dois pontos em um grafo ponderado.
 */
public class Dijkstra {
	/**
	 * Executa o algoritmo de Dijkstra para encontrar o menor caminho entre a origem e o destino.
	 * 
	 * @param grafo A estrutura de dados (Lista / Mapa de Adjacência) contendo o mapa;
	 * @param origem O ID do vértice de origem;
	 * @param destino O ID do vértice de chegada;
	 * @return Um objeto ResultadoDijkstra contendo a rota, o custo, nós visitados e o tempo gasto.
	 */
	public ResultadoDijkstra menorCaminho (ListaAdjacencia grafo, int origem, int destino) {
		long tempoInicio = System.currentTimeMillis();
		int nosVisitados = 0;
		
		// Estruturas de controle do algoritmo.
		Map <Integer, Integer> distancias = new HashMap<>();
		Map <Integer, Integer> predecessores = new HashMap<>();
		PriorityQueue<NoDistancia> filaPrioridade = new PriorityQueue<>();
		Set <Integer> visitados = new HashSet<>();
		Map <Integer, List<Aresta>> mapaGrafo = grafo.getListaAdjacencia();
		
		// Inicializa todas as distâncias com um valor "infinito".
		// Isso significa que, no início, a distância até qualquer vértice é desconhecida.
		for (Integer vertice : mapaGrafo.keySet()) {
			distancias.put(vertice, Integer.MAX_VALUE);
		}
		
		// Configura o ponto de partida: a distância da origem até ela mesma é 0.
		distancias.put(origem, 0);
		filaPrioridade.add(new NoDistancia(origem,0));
		
		// O loop principal continua rodando enquanto houver caminhos possíveis para explorar.
		while (!filaPrioridade.isEmpty()) {
			// Retira o vértice mais próximo da fila (menor custo -> maior prioridade).
			NoDistancia atual = filaPrioridade.poll();
			int u = atual.vertice;
			
			// Se já este vértice já foi analisado antes, ele é ignorado.
			if (visitados.contains(u)) continue;
			visitados.add(u);
			nosVisitados++;
			
			// Otimização: se o vértice retirado é o destino, o menor caminho foi encontrado e a busca cessa.
			if (u == destino) break;
			
			// Analisa todas as arestas (ruas) que saem do vértice (cruzamento) atual.
			for (Aresta vizinho : mapaGrafo	.getOrDefault(u, new ArrayList<>())) {
				// Se o vizinho já foi visitado, ele é ignorado.
				if (visitados.contains(vizinho.destino)) continue;
				
				// Calcula qual seria a distância total se esse caminho fosse escolhido.
				int novaDistancia = distancias.get(u) + vizinho.peso;
				
				// Processo de relaxamento: se esse novo caminho for mais rápido que o
				// melhor caminho conhecido até o momento, as informações são atualizadas.
				if (novaDistancia < distancias.getOrDefault(vizinho.destino, Integer.MAX_VALUE)) {
					distancias.put(vizinho.destino, novaDistancia);
					predecessores.put(vizinho.destino, u); // Guarda o vértice de onde se veio.
					filaPrioridade.add(new NoDistancia(vizinho.destino, novaDistancia));
				}
			}
		}
		
		// Reconstruindo o caminho
		List <Integer> caminho = new ArrayList<>();
		Integer passo = destino;
		
		// Verifica o destino foi alcançado. Se sim, obtém-se o caminho inverso com o mapa de predecessores.
		if (predecessores.get(passo) != null || passo == origem) {
			while (passo != null) {
				caminho.add(passo);
				passo = predecessores.get(passo);
			}
			// Como o caminho é montado do destino até a origem, inverte-se a lista final
			Collections.reverse(caminho);
		}
		
		long tempoFim = System.currentTimeMillis();
		int custoFinal = distancias.getOrDefault(destino, -1);
		
		return new ResultadoDijkstra(caminho, custoFinal, nosVisitados, (tempoFim - tempoInicio));
	}
}
