/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {Component, Input} from '@angular/core';
import {isContentElement, isEventElement, LayoutElement} from "@vp/landing-page-utils-types";
import {ContentElementComponent} from "@vp/landing-page-ui-components";
import {EventElementComponent} from "../event-element/event-element.component";


@Component({
	selector: 'vp-layout-element',
	standalone: true,
	templateUrl: './layout-element.component.html',
	imports: [
		ContentElementComponent,
		EventElementComponent
	]
})
export class LayoutElementComponent {
	@Input({ required: true }) layoutElement!: LayoutElement;
	protected readonly isContentElement = isContentElement;
	protected readonly isEventElement = isEventElement;
}