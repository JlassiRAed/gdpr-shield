package io.github.jlassiraed.gdpr.core.facade.port.in;

import io.github.jlassiraed.gdpr.core.erasure.port.in.SubjectErasure;
import io.github.jlassiraed.gdpr.core.export.port.in.SubjectExport;
import io.github.jlassiraed.gdpr.core.protection.port.in.DataProtection;

/**
 * Entry point of the library, gathering every operation. Code that needs only some of them should
 * depend on the narrower port: {@link DataProtection}, {@link SubjectErasure} or {@link SubjectExport}.
 */
public interface Gdpr extends DataProtection, SubjectErasure, SubjectExport {}
