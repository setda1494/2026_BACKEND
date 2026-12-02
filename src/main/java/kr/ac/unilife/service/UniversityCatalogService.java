package kr.ac.unilife.service;

import kr.ac.unilife.domain.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.LoggerFactory;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@Service
@Transactional(readOnly=true)
public class UniversityCatalogService implements ApplicationRunner {
    private static final Set<String> REGIONS=Set.of("서울특별시","부산광역시","대구광역시","인천광역시","광주광역시","대전광역시","울산광역시","세종특별자치시","경기도","강원특별자치도","충청북도","충청남도","전북특별자치도","전라남도","경상북도","경상남도","제주특별자치도");
    // This is the official public dataset download, not the API-key protected GW REST service.
    static final String OFFICIAL_DOWNLOAD="https://www.data.go.kr/download/standard.json?publicDataPk=15107736&colNmList=SCHL_NM&colNmList=SCHL_ENG_NM&colNmList=MAINBRANCH_NM&colNmList=UNIV_SE_NM&colNmList=SCHL_SE_NM&colNmList=FNDN_FORM_SE_NM&colNmList=CTPV_CD&colNmList=CTPV_NM&colNmList=LCTN_ROAD_NM_ADDR&colNmList=LCTN_LOTNO_ADDR&colNmList=STR_NM_ZIP&colNmList=LCTN_ZIP&colNmList=HMPG_ADDR&colNmList=RPRS_TEL_NO&colNmList=RPRS_FXNO&colNmList=FNDN_YMD&colNmList=CRTR_YR&colNmList=CRTR_YMD&totalCount=1995&svcTableNm=tn_pubr_public_univ_info_svc&perPage=10000&page=1";
    private static final int MAX_BYTES=8*1024*1024;
    private final UniversityRepository universities;
    @Value("${app.university.refresh-on-startup:false}") private boolean refreshOnStartup;
    public UniversityCatalogService(UniversityRepository universities) { this.universities=universities; }
    public List<University> search(String query) { return search(query,null,null); }
    public List<University> search(String query,String region,String schoolType) {
        region=region==null || region.isBlank()?null:region.strip();
        schoolType=schoolType==null || schoolType.isBlank()?null:schoolType.strip();
        if((region!=null && !REGIONS.contains(region)) || (schoolType!=null && !Set.of("UNIV","COLLEGE").contains(schoolType)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"지역 또는 학교 유형을 다시 선택해 주세요.");
        String term=query==null?"":query.strip().toLowerCase(Locale.ROOT);
        if(term.length()>100) return List.of();
        term=term.replace("!","!!").replace("%","!%").replace("_","!_");
        return universities.search("%"+term+"%",region,schoolType,PageRequest.of(0,30));
    }
    public University selection(Long id) {
        if(id==null) return null;
        return universities.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,"검색 결과에서 대학교를 다시 선택해 주세요."));
    }
    @Override @Transactional
    public void run(ApplicationArguments args) throws IOException {
        // Insert missing snapshot rows and backfill the new nullable type only; never erase a fresher DB cache on restart.
        for(CatalogRow row:bundledRows()) {
            University university=universities.findByCatalogKey(row.key()).orElse(null);
            if(university==null) apply(row);
            else if(university.getSchoolType()==null) university.setSchoolType(row.type());
        }
        if(refreshOnStartup) {
            try {
                int count=importOfficialJson(downloadOfficial());
                LoggerFactory.getLogger(getClass()).info("Official university cache refreshed: {} campuses",count);
            }
            catch(IOException ex) { LoggerFactory.getLogger(getClass()).warn("University refresh failed; existing cache retained: {}",ex.getMessage()); }
        }
    }
    static byte[] downloadOfficial() throws IOException {
        HttpURLConnection connection=(HttpURLConnection)URI.create(OFFICIAL_DOWNLOAD).toURL().openConnection();
        connection.setConnectTimeout(5000); connection.setReadTimeout(15000); connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept","application/json");
        try {
            if(connection.getResponseCode()!=200) throw new IOException("Official download returned HTTP "+connection.getResponseCode());
            try(InputStream input=connection.getInputStream()) {
                byte[] bytes=input.readNBytes(MAX_BYTES+1);
                if(bytes.length>MAX_BYTES) throw new IOException("Official download exceeds size limit");
                return bytes;
            }
        } finally { connection.disconnect(); }
    }
    @Transactional(rollbackFor=IOException.class)
    public int importOfficialJson(byte[] bytes) throws IOException {
        List<CatalogRow> rows=parseOfficialJson(bytes);
        // Parse and validate the complete response before any mutation; transaction commits the entire upsert together.
        for(CatalogRow row:rows) apply(row);
        return rows.size();
    }
    private void apply(CatalogRow row) {
        University university=universities.findByCatalogKey(row.key()).orElse(null);
        if(university==null) university=new University(row.key(),row.officialCode(),row.name(),row.campus(),row.region(),row.website(),row.calendarUrl());
        else university.updateCatalogDetails(university.getOfficialCode(),row.name(),row.campus(),row.region(),row.website(),null);
        university.setSchoolType(row.type());
        universities.save(university);
    }
    static List<CatalogRow> parseOfficialJson(byte[] bytes) throws IOException {
        if(bytes.length>MAX_BYTES) throw new IOException("Official download exceeds size limit");
        JsonNode source=new ObjectMapper().reader().with(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(bytes);
        if(source==null || !source.isArray() || source.size()<1000 || source.size()>=10000) throw new IOException("Incomplete official dataset");
        Map<String,CatalogRow> bundled=new HashMap<>();
        for(CatalogRow row:bundledRows()) bundled.put(row.key(),row);
        List<CatalogRow> selected=new ArrayList<>(); Set<String> keys=new HashSet<>(),regions=new HashSet<>();
        for(JsonNode record:source) {
            String sourceType=required(record,"UNIV_SE_NM",30);
            if(!Set.of("대학","전문대학","대학원").contains(sourceType)) throw new IOException("Unknown source school type");
            if(sourceType.equals("대학원")) continue;
            String name=required(record,"SCHL_NM",200), branch=required(record,"MAINBRANCH_NM",100), region=required(record,"CTPV_NM",100);
            if(!REGIONS.contains(region)) throw new IOException("Unknown source region");
            required(record,"CRTR_YR",4); required(record,"CRTR_YMD",10);
            String key=catalogKey(name,branch,region);
            if(!keys.add(key)) throw new IOException("Duplicate source campus");
            regions.add(region);
            CatalogRow previous=bundled.get(key);
            String campus=branch;
            int parenthesis=name.lastIndexOf('(');
            if(parenthesis>0 && name.endsWith(")") && !name.endsWith("(산업대)")) {
                campus=name.substring(parenthesis+1,name.length()-1)+" · "+branch; name=name.substring(0,parenthesis).strip();
            }
            if(previous!=null) campus=previous.campus();
            if(campus.length()>150) throw new IOException("Source campus exceeds field limit");
            String website=record.path("HMPG_ADDR").asText("").strip();
            if(!website.isEmpty() && !website.matches("(?i)^https?://.*")) website="https://"+website;
            if(!website.isEmpty()) {
                try { URI uri=URI.create(website); if(!Set.of("http","https").contains(uri.getScheme()) || uri.getHost()==null || uri.getUserInfo()!=null || website.length()>1000) throw new IllegalArgumentException(); }
                catch(IllegalArgumentException ex) { throw new IOException("Invalid source homepage"); }
            }
            selected.add(new CatalogRow(key,name,campus,region,website,sourceType.equals("대학")?"UNIV":"COLLEGE"));
        }
        // Conservative completeness gate: partial downloads never replace the known nationwide cache.
        if(source.size()!=1995 || selected.size()<400 || selected.size()>1000 || regions.size()!=17) throw new IOException("Incomplete nationwide campus dataset");
        return selected;
    }
    private static String required(JsonNode record,String field,int max) throws IOException {
        JsonNode value=record.get(field);
        if(value==null || !value.isTextual() || value.asText().isBlank() || value.asText().length()>max) throw new IOException("Missing or invalid source field: "+field);
        return value.asText().strip();
    }
    private static String catalogKey(String name,String branch,String region) {
        if(branch.equals("본교") && region.equals("서울특별시")) {
            String preserved=switch(name) { case "동양미래대학교" -> "dongyang-mirae-main"; case "고려대학교" -> "korea-seoul"; case "서울대학교" -> "seoul-national-main"; case "연세대학교" -> "yonsei-sinchon"; default -> null; };
            if(preserved!=null) return preserved;
        }
        try { return "public-"+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((name+"|"+branch+"|"+region).getBytes(StandardCharsets.UTF_8))).substring(0,24); }
        catch(java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
    private static List<CatalogRow> bundledRows() throws IOException {
        List<CatalogRow> rows=new ArrayList<>();
        try(PushbackReader reader=new PushbackReader(new InputStreamReader(new ClassPathResource("university-catalog.csv").getInputStream(),StandardCharsets.UTF_8),1)) {
            readCsvRow(reader); List<String> row;
            while((row=readCsvRow(reader))!=null) {
                if(row.size()==1 && row.getFirst().isBlank()) continue;
                if(row.size()!=8 || !Set.of("UNIV","COLLEGE").contains(row.get(7))) throw new IOException("Invalid university catalog row");
                rows.add(new CatalogRow(row.get(0),row.get(2),row.get(3),row.get(4),row.get(5),row.get(7),blankToNull(row.get(1)),blankToNull(row.get(6))));
            }
        }
        return rows;
    }
    record CatalogRow(String key,String name,String campus,String region,String website,String type,String officialCode,String calendarUrl) {
        CatalogRow(String key,String name,String campus,String region,String website,String type) { this(key,name,campus,region,website,type,null,null); }
    }
    private static String blankToNull(String value) { return value.isBlank()?null:value; }
    static List<String> readCsvRow(PushbackReader reader) throws IOException {
        List<String> cells=new ArrayList<>(); StringBuilder cell=new StringBuilder();
        boolean quoted=false,closed=false,started=false; int next;
        while((next=reader.read())!=-1) {
            char ch=(char)next; started=true;
            if(quoted) {
                if(ch=='"') {
                    int following=reader.read();
                    if(following=='"') cell.append('"');
                    else { quoted=false; closed=true; if(following!=-1) reader.unread(following); }
                } else cell.append(ch);
            } else if(ch==',') { cells.add(cell.toString()); cell.setLength(0); closed=false; }
            else if(ch=='\n' || ch=='\r') {
                if(ch=='\r') { int following=reader.read(); if(following!=-1 && following!='\n') reader.unread(following); }
                cells.add(cell.toString()); return cells;
            } else if(ch=='"' && cell.isEmpty() && !closed) quoted=true;
            else {
                if(closed || ch=='"') throw new IOException("Malformed quoted CSV field");
                cell.append(ch);
            }
        }
        if(quoted) throw new IOException("Unclosed quoted CSV field");
        if(!started) return null;
        cells.add(cell.toString()); return cells;
    }
}
