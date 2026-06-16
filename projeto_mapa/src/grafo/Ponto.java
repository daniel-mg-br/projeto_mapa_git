package grafo;

/**
 * Representa um ponto bidimensional no espaço.
 * Utilizado para armazenar as coordenadas geográficas (em UTM) dos vértices do grafo,
 * permitindo o desenho e cálculo de distâncias reais no mapa.
 */
public class Ponto {
	/**A coordenada X é a longitude (easting em UTM).*/
	public double x;
	
	/**A coordenada Y é latidute (northing em UTM).*/
	public double y;
	
	/**
	 * Construtor para inicializar um novo ponto geográfico.
	 * 
	 * @param x A posição no eixo X;
	 * @param y A posição no eixo Y.
	 */
    public Ponto(double x, double y) {
        this.x = x;
        this.y = y;
    }
}
