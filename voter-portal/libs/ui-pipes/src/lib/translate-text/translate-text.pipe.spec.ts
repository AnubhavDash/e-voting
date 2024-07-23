/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import {TestBed} from '@angular/core/testing';
import {TranslateTextPipe} from "./translate-text.pipe";
import {TranslateService} from "@ngx-translate/core";
import {TranslatableText} from "@vp/util-types";

describe('TranslateTextPipe', () => {
	let pipe: TranslateTextPipe;

	beforeEach(() => {
		TestBed.configureTestingModule({
			declarations: [TranslateTextPipe],
			providers: [
				TranslateTextPipe,
				{
					provide: TranslateService,
					useValue: {
						currentLang: 'FR',
					},
				},
			],
		});
		pipe = TestBed.inject(TranslateTextPipe);
	});

	it('create an instance', () => {
		expect(pipe).toBeTruthy();
	});

	it('translate valid TranslatableText', () => {
		const translatableText: TranslatableText = {
			DE: 'DE: text',
			FR: 'FR: text',
			IT: 'IT: text',
			RM: 'RM: text',
		}
		expect(pipe.transform(translatableText)).toBe('FR: text');
	});
});
