package kr.ac.unilife.domain;
public enum Progress {
    PLANNED("예정"), IN_PROGRESS("진행 중"), DONE("완료");
    private final String label;
    Progress(String label) { this.label=label; }
    public String getLabel() { return label; }
}
