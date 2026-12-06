package model;

public record Course(String code, String name) {
    @Override
    public String toString() {
        return code + " - " + name;
    }
}
