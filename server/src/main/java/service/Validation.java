package service;

final class Validation {
    private Validation() {}

    static void requirePresent(Object... values) throws BadRequestException {
        for (Object value : values) {
            if (value == null || (value instanceof String text && text.isBlank())) {
                throw new BadRequestException("Error: bad request");
            }
        }
    }
}
