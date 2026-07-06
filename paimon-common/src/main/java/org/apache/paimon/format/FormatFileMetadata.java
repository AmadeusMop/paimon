/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.paimon.format;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Key-value metadata stored in a format file header (for example Avro file metadata). */
public final class FormatFileMetadata implements Serializable {

    private static final FormatFileMetadata EMPTY = new FormatFileMetadata(Collections.emptyMap());

    private final Map<String, String> metadata;

    private FormatFileMetadata(Map<String, String> metadata) {
        this.metadata = metadata;
    }

    public static FormatFileMetadata empty() {
        return EMPTY;
    }

    public static FormatFileMetadata of(Map<String, String> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return empty();
        }
        return new FormatFileMetadata(Collections.unmodifiableMap(new LinkedHashMap<>(metadata)));
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean isEmpty() {
        return metadata.isEmpty();
    }

    public Map<String, String> asMap() {
        return metadata;
    }

    public void forEach(MetadataConsumer consumer) {
        for (Map.Entry<String, String> entry : metadata.entrySet()) {
            consumer.accept(entry.getKey(), entry.getValue());
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FormatFileMetadata)) {
            return false;
        }
        FormatFileMetadata that = (FormatFileMetadata) o;
        return Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(metadata);
    }

    /** Consumer for metadata key-value pairs. */
    @FunctionalInterface
    public interface MetadataConsumer {
        void accept(String key, String value);
    }

    /** Builder for {@link FormatFileMetadata}. */
    public static final class Builder {
        private final Map<String, String> metadata = new LinkedHashMap<>();

        public Builder put(String key, String value) {
            metadata.put(key, value);
            return this;
        }

        public Builder putAll(Map<String, String> metadata) {
            this.metadata.putAll(metadata);
            return this;
        }

        public FormatFileMetadata build() {
            return FormatFileMetadata.of(metadata);
        }
    }
}
