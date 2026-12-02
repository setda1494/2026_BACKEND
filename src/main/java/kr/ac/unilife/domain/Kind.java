package kr.ac.unilife.domain;
public enum Kind {
    ASSIGNMENT("과제"), TODO("개인 할 일"), EXAM("시험"), EVENT("학사 일정");
    private final String label;
    Kind(String label) { this.label=label; }
    public String getLabel() { return label; }
}
