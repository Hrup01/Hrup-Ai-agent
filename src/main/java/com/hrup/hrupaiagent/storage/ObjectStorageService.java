package com.hrup.hrupaiagent.storage;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Stores generated files and returns a URL that users can access.
 */
public interface ObjectStorageService {

    String upload(Path localFile, String objectName) throws IOException;
}
