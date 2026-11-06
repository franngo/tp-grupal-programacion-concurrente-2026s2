package ar.edu.unq.implementacion;

public enum CardType {
    CLUB, DIAMOND, HEART, SPADE;

    public static CardType toCardType(String fileName) {

        String name = fileName.toLowerCase();

        if (name.contains("club")) {
            return CLUB;
        }
        if (name.contains("diamond")) {
            return DIAMOND;
        }
        if (name.contains("heart")) {
            return HEART;
        }
        if (name.contains("spade")) {
            return SPADE;
        }

        throw new IllegalArgumentException(
                "Tipo de carta desconocido: " + fileName
        );
    }
}
