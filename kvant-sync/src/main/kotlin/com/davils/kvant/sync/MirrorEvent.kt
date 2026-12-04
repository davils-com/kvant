/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.davils.kvant.sync

import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.watch.WatchEvent

/**
 * What a mirror of a prefix reports: the keys of the snapshot, the warm history if it was asked for, the end of the
 * snapshot, then every change and, if it was asked for, the progress of the watch.
 *
 * @since 1.0.0
 */
public sealed interface MirrorEvent {
    /**
     * A key as the snapshot holds it.
     *
     * @property kv the key and its value.
     * @since 1.0.0
     */
    public class Loaded internal constructor(public val kv: KeyValue) : MirrorEvent {
        /**
         * Compares the key.
         *
         * @param other the other value.
         * @return whether [other] loaded an equal key.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Loaded && other.kv == kv

        /**
         * Hashes the key.
         *
         * @return the hash.
         * @since 1.0.0
         */
        override fun hashCode(): Int = kv.hashCode()

        /**
         * Shows the key without its content.
         *
         * @return the event as text.
         * @since 1.0.0
         */
        override fun toString(): String = "Loaded(kv=$kv)"
    }

    /**
     * The snapshot is complete; the mirror holds the prefix as it was at [revision].
     *
     * @property revision the revision of the snapshot.
     * @since 1.0.0
     */
    public class Synced internal constructor(public val revision: Long) : MirrorEvent {
        /**
         * Compares the revision.
         *
         * @param other the other value.
         * @return whether [other] synced at the same revision.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Synced && other.revision == revision

        /**
         * Hashes the revision.
         *
         * @return the hash.
         * @since 1.0.0
         */
        override fun hashCode(): Int = revision.hashCode()

        /**
         * Shows the revision.
         *
         * @return the event as text.
         * @since 1.0.0
         */
        override fun toString(): String = "Synced(revision=$revision)"
    }

    /**
     * A change after the snapshot.
     *
     * @property event what changed.
     * @since 1.0.0
     */
    public class Changed internal constructor(public val event: WatchEvent) : MirrorEvent {
        /**
         * Compares the change.
         *
         * @param other the other value.
         * @return whether [other] reports an equal change.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Changed && other.event == event

        /**
         * Hashes the change.
         *
         * @return the hash.
         * @since 1.0.0
         */
        override fun hashCode(): Int = event.hashCode()

        /**
         * Shows the change without its content.
         *
         * @return the event as text.
         * @since 1.0.0
         */
        override fun toString(): String = "Changed(event=$event)"
    }

    /**
     * A change at or before the revision of the snapshot and after [MirrorBuilder.historyFrom], emitted before
     * [Synced]; the snapshot already holds its outcome.
     *
     * @property event what changed.
     * @since 1.2.0
     */
    public class History internal constructor(public val event: WatchEvent) : MirrorEvent {
        /**
         * Compares the change.
         *
         * @param other the other value.
         * @return whether [other] reports an equal change of the history.
         * @since 1.2.0
         */
        override fun equals(other: Any?): Boolean = other is History && other.event == event

        /**
         * Hashes the change.
         *
         * @return the hash.
         * @since 1.2.0
         */
        override fun hashCode(): Int = event.hashCode()

        /**
         * Shows the change without its content.
         *
         * @return the event as text.
         * @since 1.2.0
         */
        override fun toString(): String = "History(event=$event)"
    }

    /**
     * The mirror has seen every change up to [revision]: no change at or below it follows, so [revision] is a
     * bookmark to resume from. Reported after [Synced] only when [MirrorBuilder.isProgressNotified] is set.
     *
     * @property revision the revision every change up to which was emitted.
     * @since 1.2.0
     */
    public class Progress internal constructor(public val revision: Long) : MirrorEvent {
        /**
         * Compares the revision.
         *
         * @param other the other value.
         * @return whether [other] reports progress up to the same revision.
         * @since 1.2.0
         */
        override fun equals(other: Any?): Boolean = other is Progress && other.revision == revision

        /**
         * Hashes the revision.
         *
         * @return the hash.
         * @since 1.2.0
         */
        override fun hashCode(): Int = revision.hashCode()

        /**
         * Shows the revision.
         *
         * @return the event as text.
         * @since 1.2.0
         */
        override fun toString(): String = "Progress(revision=$revision)"
    }
}
