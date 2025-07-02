/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {LayoutElement} from "./layout-element";
import {HeaderConfiguration} from "./header-configuration";

export interface PageConfiguration {
	headerConfiguration: HeaderConfiguration;
	layoutConfiguration: LayoutElement[];
}