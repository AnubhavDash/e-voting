/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */

import {CommonModule} from '@angular/common';
import {NgModule} from '@angular/core';
import {MarkdownPipe} from './markdown/markdown.pipe';
import {TranslateTextPipe} from "./translate-text/translate-text.pipe";

@NgModule({
	imports: [CommonModule],
	declarations: [MarkdownPipe, TranslateTextPipe],
	exports: [MarkdownPipe, TranslateTextPipe],
})
export class UiPipesModule {
}
