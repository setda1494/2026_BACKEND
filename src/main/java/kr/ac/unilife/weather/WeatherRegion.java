package kr.ac.unilife.weather;

import java.util.*;

record WeatherRegion(String name, String city, double latitude, double longitude) {
    private static final List<WeatherRegion> REGIONS=List.of(
        new WeatherRegion("서울", "서울",37.5665,126.9780), new WeatherRegion("부산","부산",35.1796,129.0756),
        new WeatherRegion("대구","대구",35.8714,128.6014), new WeatherRegion("인천","인천",37.4563,126.7052),
        new WeatherRegion("광주","광주",35.1595,126.8526), new WeatherRegion("대전","대전",36.3504,127.3845),
        new WeatherRegion("울산","울산",35.5384,129.3114), new WeatherRegion("세종","세종",36.4800,127.2890),
        new WeatherRegion("경기","수원",37.2636,127.0286), new WeatherRegion("강원","춘천",37.8813,127.7300),
        new WeatherRegion("충북","청주",36.6424,127.4890), new WeatherRegion("충남","홍성",36.6012,126.6608),
        new WeatherRegion("전북","전주",35.8242,127.1480), new WeatherRegion("전남","무안",34.9905,126.4817),
        new WeatherRegion("경북","안동",36.5684,128.7294), new WeatherRegion("경남","창원",35.2280,128.6811),
        new WeatherRegion("제주","제주",33.4996,126.5312));
    static Optional<WeatherRegion> find(String raw) {
        if(raw==null) return Optional.empty();
        String name=raw.strip().replace(" ","");
        name=switch(name) {
            case "경기도" -> "경기"; case "강원도","강원특별자치도" -> "강원";
            case "충청북도" -> "충북"; case "충청남도" -> "충남";
            case "전라북도","전북특별자치도" -> "전북"; case "전라남도" -> "전남";
            case "경상북도" -> "경북"; case "경상남도" -> "경남";
            case "제주도","제주특별자치도" -> "제주";
            default -> name.replace("특별자치시","").replace("특별시","").replace("광역시","");
        };
        String key=name;
        return REGIONS.stream().filter(r -> r.name.equals(key)).findFirst();
    }
    String label() { return name+" · 대표지역 "+city; }
}
