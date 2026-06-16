package parsing;
import java.util.*;
import java.io.*;
import grafo.*;

/**
 * Classe responsável por analisar (fazer o parsing) de arquivos OSM (OpenStreetMap) e convertê-los em
 * grafos (Lista / Mapa de Adjacência).
 * 
 * O algoritmo lê o arquivo sequencialmente para extrair nós (nodes) e caminhos (ways), ignorando
 * construções (contornos) e outros pontos, focando apenas em ruas.
 */
public class ConverteOSM {
	
	/**
	 * Método auxiliar para extrair valores de atributos XML em uma linha de texto.
	 * É mais rápido que usar a biblioteca de XML apenas para extrair IDs e coordenadas.
	 * 
	 * @param linha A String contendo a linha atual do arquivo;
	 * @param atributo O nome do atributo a ser buscado ("id=", "lat=");
	 * @return O valor em formato String que está entre as aspas do atributo.
	 */
	private String extrairAtributo(String linha, String atributo) {
		int inicio = linha.indexOf(atributo) + atributo.length() + 1;
		int fim = linha.indexOf("\"", inicio);
		return linha.substring(inicio, fim);
	}
	
	/**
	 * Realiza a leitura e conversão do OSM (mapa) para o grafo em memória.
	 * 
	 * @param caminhoArquivo O caminho completo do arquivo .osm;
	 * @return	Um objeto ListaAdjacencia contendo os cruzamentos, ruas e coordenadas limpas.
	 */
	public ListaAdjacencia carregarMapa(String caminhoArquivo) { 
		ListaAdjacencia grafo = new ListaAdjacencia();
		
		// O OSM usa IDs do tipo long muito grandes, então eles estão sendo mapeados para números
		// sequenciais internos (1, 2, 3, ...) para otimizar a memória e a visualização.
		Map <Long, Integer> idInterno = new HashMap<>();
		int contadorIdInterno = 0;
			
		// Try-with-resources para garantir que o arquivo será fechado mesmo em caso de erro.
		try (BufferedReader br = new BufferedReader(new FileReader(caminhoArquivo))) {
			String linha;
			
			// Flags de estado para o parser saber onde está no XML.
			boolean dentroDaVia = false;
			boolean maoDupla = true;
			boolean ehRua = false;
			
			// Guarda temporariamente os vértices que formam a rua atual sendo lida.
			List <Long> nosViaAtual = new ArrayList<>();
			
			// Leitura sequencial linha por linha.
			while ((linha = br.readLine()) != null) {
				
				// Leitura dos vértices (nodes).
				if (linha.contains("<node")) 
				{
					long idOriginal = Long.parseLong(extrairAtributo(linha, "id="));
					double lat = Double.parseDouble(extrairAtributo(linha, "lat="));
					double lon = Double.parseDouble(extrairAtributo(linha, "lon="));
					
					// Converte as coordenadas GPS (graus) para coordenadas UTM (metros).
					double[] utm = CoordUTM.converterParaUTM(lat, lon);
					Ponto p = new Ponto(utm[0], utm[1]);
					
					// Registra o mapeamento do ID original para o ID simplificado e adiciona o vértice ao grafo.
					idInterno.put(idOriginal, contadorIdInterno);
					grafo.adicionarVertice(contadorIdInterno);
					grafo.adicionarCoordenada(contadorIdInterno, p);
					
					contadorIdInterno++;
				}
				
				// Leitura de caminhos (ways).
				else if (linha.contains("<way")) 
				{
					dentroDaVia = true;
					
					// Assume os padrões iniciais até encontrar tags que indicam o contrário.
					maoDupla = true;
					ehRua = false;
					nosViaAtual.clear();
				}
				
				// Captura as referências de nós que formam esse caminho.
				else if (dentroDaVia && linha.contains("<nd ref="))
				{
					long ref = Long.parseLong(extrairAtributo(linha, "ref="));
					nosViaAtual.add(ref);
				}
				
				// Verifica se a rua é de mão única.
				else if (dentroDaVia && linha.contains("<tag k=\"oneway\""))
				{
					if (linha.contains("v=\"yes\"") || linha.contains("v=\"1\"") || linha.contains("v=\"true\"")) {
						maoDupla = false;
					}
				}
				
				// Verifica se o caminho é transitável (para ignorar prédios, etc)
				else if (dentroDaVia && linha.contains("<tag k=\"highway\""))
				{
					ehRua = true;
				}
				
				// Fechamento dos caminhos e conexões de arestas
				else if (linha.contains("</way>"))
				{
					dentroDaVia = false;
					
					// Se o caminho que acabou de fechar for realmente uma rua, cria as conexões no grafo
					if (ehRua)
					{
						for (int i = 0; i < nosViaAtual.size() - 1; i++) {
							long idOrigem = nosViaAtual.get(i);
							long idDestino = nosViaAtual.get(i+1);
							
							// Busca os IDs simplificados no mapa interno
							Integer idOrigemFinal = idInterno.get(idOrigem);
							Integer idDestinoFinal = idInterno.get(idDestino);
							
							if (idOrigemFinal != null && idDestinoFinal != null) {
								Ponto p1 = grafo.getCoordenadas().get(idOrigemFinal);
								Ponto p2 = grafo.getCoordenadas().get(idDestinoFinal);
								
								// Calcula a distância euclidiana (em metros) para ser o peso da aresta
								int distancia = (int) Math.sqrt(Math.pow(p2.x - p1.x, 2) + Math.pow(p2.y - p1.y, 2));
								grafo.adicionarAresta(idOrigemFinal, idDestinoFinal, distancia, maoDupla);
							}
						}
					}
				}
			}
			
			// Limpeza de nós isolados gerados pelo arquivo OSM
			List <Integer> verticesExtra = new ArrayList<>();
			Map <Integer, List<Aresta>> adj = grafo.getListaAdjacencia();
			Set<Integer> nosConectados = new HashSet<>();
			
			// Registra todoso os nós que possuem ruas saindo ou chegando até eles
			for (Integer u : adj.keySet()) {
				if (!adj.get(u).isEmpty()) {
					nosConectados.add(u);
					
					for (Aresta a : adj.get(u)) {
						nosConectados.add(a.destino);
					}
				}
			}
			
			// Identifica os nós isolados (sem conexões)
			for (Integer u : adj.keySet()) {
				if (!nosConectados.contains(u)) {
					verticesExtra.add(u);
				}
			}
			
			// Remove esses nós para economizar memória e limpar a visualização
			for (Integer v : verticesExtra) {
				grafo.removerVertice(v);
				grafo.getCoordenadas().remove(v);
			}
			
			int verticesValidos = contadorIdInterno - verticesExtra.size();
			System.out.println("Mapa carregado com sucesso! Total de vértices: " + verticesValidos);
			
		} catch (IOException e) {
			System.out.println("Erro ao ler arquivo: " + e.getMessage());
		}
		
		return grafo;
	}
}
