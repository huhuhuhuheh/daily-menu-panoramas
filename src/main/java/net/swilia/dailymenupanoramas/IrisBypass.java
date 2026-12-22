package net.swilia.dailymenupanoramas;

import java.lang.reflect.Field;

public final class IrisBypass {
	public static volatile boolean captureActive;

	private static final Field BYPASS = findBypass();
	private static boolean previousBypass;
	private static boolean setFailed;
	private static int depth;

	public static boolean supported() {
		return BYPASS != null;
	}

	public static boolean setFailed() {
		return setFailed;
	}

	private IrisBypass() {
	}

	private static Field findBypass() {
		try {
			return Class.forName("net.irisshaders.iris.vertices.ImmediateState").getField("bypass");
		} catch (Throwable ignored) {
			return null;
		}
	}

	public static synchronized void beginCapture() {
		if (depth++ == 0) {
			captureActive = true;
			setFailed = false;

			if (BYPASS != null) {
				try {
					previousBypass = BYPASS.getBoolean(null);
					BYPASS.setBoolean(null, true);
				} catch (Throwable ignored) {
					setFailed = true;
				}
			}
		}
	}

	public static synchronized void endCapture() {
		if (depth == 0) {
			return;
		}

		if (--depth == 0) {
			captureActive = false;

			if (BYPASS != null) {
				try {
					BYPASS.setBoolean(null, previousBypass);
				} catch (Throwable ignored) {
				}
			}
		}
	}
}