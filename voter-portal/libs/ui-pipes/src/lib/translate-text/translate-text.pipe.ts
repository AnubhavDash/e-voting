/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import {Pipe, PipeTransform} from '@angular/core';
import {TranslateService} from "@ngx-translate/core";
import {TranslatableText} from "@vp/util-types";

@Pipe({
	name: 'translateText',
})
export class TranslateTextPipe implements PipeTransform {
	constructor(private readonly translate: TranslateService) {
	}

	transform(value?: TranslatableText): string {
		const currentLang = this.translate.currentLang;
		return value && currentLang in value ? value[currentLang as keyof typeof value] : '';
	}
}