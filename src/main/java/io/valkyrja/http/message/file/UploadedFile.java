/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.file;

import io.valkyrja.http.message.file.contract.UploadedFileContract;
import io.valkyrja.http.message.file.enum_.UploadError;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileAlreadyMovedException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidDirectoryException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidUploadedFileException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileMoveFailureException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileUnableToWriteFileException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileUploadErrorException;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.stream.contract.StreamContract;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public class UploadedFile implements UploadedFileContract {

    protected boolean hasBeenMoved = false;

    protected @Nullable String file;
    protected @Nullable StreamContract stream;
    protected UploadError uploadError;
    protected int size;
    protected String fileName;
    protected String mediaType;

    public UploadedFile(
            @Nullable String file,
            @Nullable StreamContract stream,
            int size,
            @Nullable String fileName,
            @Nullable String mediaType) {
        this(file, stream, UploadError.OK, size, fileName, mediaType);
    }

    public UploadedFile(
            @Nullable String file,
            @Nullable StreamContract stream,
            UploadError uploadError,
            int size,
            @Nullable String fileName,
            @Nullable String mediaType) {
        if (uploadError == UploadError.OK && file == null && stream == null) {
            throw new UploadedFileInvalidUploadedFileException(
                    "One of file or stream are required");
        }

        this.file = file;
        this.stream = stream;
        this.uploadError = uploadError;
        this.size = size;
        this.fileName = fileName != null ? fileName : "";
        this.mediaType = mediaType != null ? mediaType : "";
    }

    @Override
    public StreamContract getStream() {
        validateNoUploadError();
        validateHasNotBeenMoved("Cannot retrieve stream after it has already been moved");

        if (this.stream != null) {
            return this.stream;
        }

        // A file with no upload error has a file or a stream, and a stream is returned above, so
        // file is always present here; requireNonNull both documents and enforces that invariant.
        String file = Objects.requireNonNull(this.file, "One of file or stream are required");

        this.stream = new Stream();

        try {
            this.stream.writeBytes(Files.readAllBytes(Paths.get(file)));
            this.stream.rewind();
        } catch (IOException e) {
            throw new UploadedFileInvalidUploadedFileException("Unable to read file: " + file);
        }

        return this.stream;
    }

    @Override
    public void moveTo(String targetPath) {
        validateNoUploadError();
        validateHasNotBeenMoved();

        String targetDirectory = getDirectoryName(targetPath);

        validateMoveToTargetDirectory(targetDirectory);

        Path source = getSourceFile();

        if (source != null) {
            writeFile(source, targetPath);
        } else {
            writeStream(targetPath);
        }

        if (this.stream != null) {
            this.stream.close();
        }

        if (source != null) {
            try {
                Files.delete(source);
            } catch (IOException e) {
                throw new UploadedFileMoveFailureException(
                        "Unable to delete original file: " + this.file);
            }
        }

        this.hasBeenMoved = true;
    }

    @Override
    public boolean hasSize() {
        return this.size != 0;
    }

    @Override
    public int getSize() {
        return this.size;
    }

    @Override
    public UploadError getError() {
        return this.uploadError;
    }

    @Override
    public boolean hasClientFilename() {
        return !this.fileName.isEmpty();
    }

    @Override
    public String getClientFilename() {
        return this.fileName;
    }

    @Override
    public boolean hasClientMediaType() {
        return !this.mediaType.isEmpty();
    }

    @Override
    public String getClientMediaType() {
        return this.mediaType;
    }

    protected void validateNoUploadError() {
        if (this.uploadError != UploadError.OK) {
            throw new UploadedFileUploadErrorException(this.uploadError);
        }
    }

    protected void validateHasNotBeenMoved() {
        validateHasNotBeenMoved(null);
    }

    protected void validateHasNotBeenMoved(@Nullable String message) {
        if (this.hasBeenMoved) {
            throw new UploadedFileAlreadyMovedException(
                    message != null ? message : "Cannot move file after it has already been moved");
        }
    }

    protected void validateMoveToTargetDirectory(String targetDirectory) {
        File dir = new File(targetDirectory);

        if (!dir.isDirectory() || !dir.canWrite()) {
            throw new UploadedFileInvalidDirectoryException(
                    "The target directory `"
                            + targetDirectory
                            + "` does not exists or is not writable");
        }
    }

    /** Get the path of the file on the disk, or null when there is none. */
    protected @Nullable Path getSourceFile() {
        return this.file != null && new File(this.file).isFile() ? Paths.get(this.file) : null;
    }

    /** Write the bytes of a file to a path. */
    protected void writeFile(Path source, String path) {
        try (InputStream in = openFile(source);
                FileOutputStream out = new FileOutputStream(path)) {
            in.transferTo(out);
        } catch (IOException e) {
            throw new UploadedFileUnableToWriteFileException("Unable to write to designated path");
        }
    }

    /** Open a file to read its bytes. */
    protected InputStream openFile(Path source) {
        try {
            return Files.newInputStream(source);
        } catch (IOException e) {
            throw new UploadedFileInvalidUploadedFileException("Unable to read file: " + source);
        }
    }

    protected void writeStream(String path) {
        try (FileOutputStream out = new FileOutputStream(path)) {
            StreamContract s = getStream();
            s.rewind();
            out.write(s.getBytes());
        } catch (IOException e) {
            throw new UploadedFileUnableToWriteFileException("Unable to write to designated path");
        }
    }

    protected String getDirectoryName(String path) {
        Path p = Paths.get(path);
        Path parent = p.getParent();
        return parent != null ? parent.toString() : ".";
    }
}
