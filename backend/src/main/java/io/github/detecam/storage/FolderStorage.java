package io.github.detecam.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 1차: 서버 컴퓨터의 폴더에 둔다. */
@Component
class FolderStorage implements FileStorage {
    private final Path folder;

    FolderStorage(@Value("${detecam.storage-folder}") Path folder) {
        this.folder = folder;
    }

    @Override
    public void put(String key, byte[] content) {
        Path file = folder.resolve(key);
        try {
            Files.createDirectories(file.getParent());
            // 쓰는 도중에 꺼져도 반쪽짜리 파일이 남지 않게, 다 쓴 다음 이름을 바꾼다
            Path unfinished = Files.createTempFile(file.getParent(), "unfinished", null);
            try {
                Files.write(unfinished, content);
                Files.move(unfinished, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(unfinished);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public byte[] get(String key) {
        try {
            return Files.readAllBytes(folder.resolve(key));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
