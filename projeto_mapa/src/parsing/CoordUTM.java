package parsing;

/**
 * Classe utilitária para conversão de coordenadas geográficas (latitude e longitude)
 * em coordenadas planas UTM (Universal Transversa de Mercator).
 * 
 * Os cálculos baseiam-se no elipsoide de referência WGS84, padrão mundial utilizado
 * por sistemas como o GPS. Esta classe está configurada para Zona UTM 23S, abrangindo
 * grande parte do Brasil (Goiás e São Paulo incluídos).
 */
public class CoordUTM {
	/** a: Raio equatorial (semi-eixo maior) do elipsoide, em metros.*/
	private static final double a = 6378137.0;
	
	/** f: Achatamento nos polos do elipsoide.*/
	private static final double f = 1.0 / 298.257223563;
	
	/** k0: Fator de escala do meridiano central para a projeção UTM.*/
	private static final double k0 = 0.9996;
	
	/** lon0_deg: Longitude do meridiano central da Zona 23S (graus decimais).*/
	private static final double lon0_deg = -45.0;
	
	/**
	 * Converte uma coordenada de latitude / longitude em graus para UTM (easting e northing).
	 * 
	 * @param latDeg Latidude em graus;
	 * @param lonDeg Longitude em graus;
	 * @return Um array de double onde o índice 0 é a coordenada X e o índice 1 é coordenada Y.
	 */
	public static double[] converterParaUTM(double latDeg, double lonDeg) {
		// e2: Quadrado da primeira excentricidade da elipsoide (medida do desvio de uma esfera perfeita).
		double e2 = f * (2-f);
		
		// ep2: Quadrado da segunda excentricidade.
		double ep2 = e2 / (1-e2);
		
		// Conversão dos graus para radianos
		double lat = Math.toRadians(latDeg);
		double lon = Math.toRadians(lonDeg);
		double lon0 = Math.toRadians(lon0_deg);
		
		// N: Raio de curvatura da Terra no plano vertical.
		double N = a / Math.sqrt(1 - e2 * Math.sin(lat) * Math.sin(lat));
		
		// T: Tangente ao quadrado da latitude.
		double T = Math.tan(lat) * Math.tan(lat);
		
		// C: Fator de correção que relaciona a excentricidade com a latitude atual.
		double C = ep2 * Math.cos(lat) * Math.cos(lat);
		
		// A: Distância angular da longitude em relação ao meridiano central.
		double A = (lon - lon0) * Math.cos(lat);
		
		// M: Distância verdadeira ao longo do meridiano central desde o Equador até a latitude atual.
		double M = a * ((1 - e2/4 - 3*e2*e2/64 - 5*e2*e2*e2/256) * lat
                - (3*e2/8 + 3*e2*e2/32 + 45*e2*e2*e2/1024) * Math.sin(2*lat)
                + (15*e2*e2/256 + 45*e2*e2*e2/1024) * Math.sin(4*lat)
                - (35*e2*e2*e2/3072) * Math.sin(6*lat));
		
		// x: Coordenada leste-oeste (easting).
		// O valor + 500000.0 é o "falso leste" adicionado para evitar coordenadas negativas.
        double x = k0 * N * (A + (1 - T + C) * Math.pow(A, 3)/6
                + (5 - 18*T + T*T + 72*C - 58*ep2) * Math.pow(A, 5)/120) + 500000.0;
        
        // y: Coordenada norte-sul (northing).
        double y = k0 * (M + N * Math.tan(lat) * (A*A/2 + (5 - T + 9*C + 4*C*C) * Math.pow(A, 4)/24
                + (61 - 58*T + T*T + 600*C - 330*ep2) * Math.pow(A, 6)/720));
        
        // Se estiver no hemisfério sul (latitude negativa), soma-se 10000000 (falso norte)
        // para evitar coordenadas negativas.
        if (latDeg < 0) y += 10000000.0;

        return new double[] {x, y};
	}
}