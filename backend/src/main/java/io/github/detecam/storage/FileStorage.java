package io.github.detecam.storage;

/** 파일을 두고 꺼내는 일만 한다. 2차에서 S3를 쓰는 구현으로 바꿔도 다른 묶음은 고치지 않는다. */
public interface FileStorage {
    /** 같은 이름의 파일이 있으면 바꾼다. */
    void put(String key, byte[] content);

    byte[] get(String key);
}
