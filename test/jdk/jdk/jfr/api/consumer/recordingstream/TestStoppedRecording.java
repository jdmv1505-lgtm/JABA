/*
 * Copyright (c) 2025, Oracle and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License version 2 only, as
 * published by the Free Software Foundation.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 *
 * Please contact Oracle, 500 Oracle Parkway, Redwood Shores, CA 94065 USA
 * or visit www.oracle.com if you need additional information or have any
 * questions.
 */

package jdk.jfr.api.consumer.recordingstream;

import jdk.jfr.Event;
import jdk.jfr.FlightRecorder;
import jdk.jfr.FlightRecorderListener;
import jdk.jfr.Recording;
import jdk.jfr.RecordingState;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingStream;

import java.util.List;
import java.util.function.Consumer;

/**
 * @test
 * @summary Tests that a RecordingStream is closed if the underlying Recording
 *          is stopped.
 * @requires vm.flagless
 * @requires vm.hasJFR
 * @library /test/lib
 * @run main/othervm jdk.jfr.api.consumer.recordingstream.TestStoppedRecording
 */
public class TestStoppedRecording {

    private static class SendEventListener implements FlightRecorderListener {
        @Override
        public void recordingStateChanged(Recording recording) {
            if (recording.getState() == RecordingState.RUNNING) {
                StopEvent e = new StopEvent();
                e.commit();
            }
        }
    }

    private static final class StopEvent extends Event {
    }

    private static final Consumer<RecordedEvent> STOP_RECORDING = e -> {
        List<Recording> recordings = FlightRecorder.getFlightRecorder().getRecordings().stream().filter(r -> r.getState() == RecordingState.RUNNING).toList();
        if (recordings.size() != 1) {
            throw new IllegalStateException("Expected one recording to be running");
        }
        Recording r = recordings.getFirst();
        r.stop();
    };

    public static void main(String... args) throws Exception {
        FlightRecorder.addListener(new SendEventListener());
        sync();
        async();
    }

    private static void sync() throws Exception {
        try (RecordingStream rs = new RecordingStream()) {
            rs.onEvent(STOP_RECORDING);
            rs.start();
        }
    }

    private static void async() throws Exception {
        try (RecordingStream rs = new RecordingStream()) {
            rs.onEvent(STOP_RECORDING);
            rs.startAsync();
            rs.awaitTermination();
            rs.stop();
        }
    }
}
